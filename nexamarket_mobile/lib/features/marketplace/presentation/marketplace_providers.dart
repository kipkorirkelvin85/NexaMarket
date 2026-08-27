import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/errors/api_error_mapper.dart';
import '../data/marketplace_repository.dart';
import '../data/models/catalog_models.dart';

final categoriesProvider = FutureProvider<List<CatalogCategory>>((ref) {
  return ref.read(marketplaceRepositoryProvider).fetchCategories();
});

final homeProductsProvider = FutureProvider<List<CatalogProduct>>((ref) async {
  final page = await ref
      .read(marketplaceRepositoryProvider)
      .fetchProducts(size: 4);
  return page.content;
});

final productDetailProvider = FutureProvider.family<CatalogProduct, String>(
  (ref, slug) => ref.read(marketplaceRepositoryProvider).fetchProduct(slug),
);

class CatalogFilters {
  const CatalogFilters({
    this.query = '',
    this.category,
    this.minPrice,
    this.maxPrice,
    this.inStock,
    this.sort = 'newest',
  });

  final String query;
  final String? category;
  final double? minPrice;
  final double? maxPrice;
  final bool? inStock;
  final String sort;

  int get activeCount => [
    category != null,
    minPrice != null,
    maxPrice != null,
    inStock != null,
    sort != 'newest',
  ].where((active) => active).length;

  CatalogFilters copyWith({
    String? query,
    String? category,
    double? minPrice,
    double? maxPrice,
    bool? inStock,
    String? sort,
    bool clearCategory = false,
    bool clearMinPrice = false,
    bool clearMaxPrice = false,
    bool clearStock = false,
  }) {
    return CatalogFilters(
      query: query ?? this.query,
      category: clearCategory ? null : (category ?? this.category),
      minPrice: clearMinPrice ? null : (minPrice ?? this.minPrice),
      maxPrice: clearMaxPrice ? null : (maxPrice ?? this.maxPrice),
      inStock: clearStock ? null : (inStock ?? this.inStock),
      sort: sort ?? this.sort,
    );
  }
}

class CatalogState {
  const CatalogState({
    this.products = const [],
    this.filters = const CatalogFilters(),
    this.loading = false,
    this.loadingMore = false,
    this.endReached = false,
    this.page = -1,
    this.totalElements = 0,
    this.error,
  });

  final List<CatalogProduct> products;
  final CatalogFilters filters;
  final bool loading;
  final bool loadingMore;
  final bool endReached;
  final int page;
  final int totalElements;
  final String? error;

  CatalogState copyWith({
    List<CatalogProduct>? products,
    CatalogFilters? filters,
    bool? loading,
    bool? loadingMore,
    bool? endReached,
    int? page,
    int? totalElements,
    String? error,
    bool clearError = false,
  }) {
    return CatalogState(
      products: products ?? this.products,
      filters: filters ?? this.filters,
      loading: loading ?? this.loading,
      loadingMore: loadingMore ?? this.loadingMore,
      endReached: endReached ?? this.endReached,
      page: page ?? this.page,
      totalElements: totalElements ?? this.totalElements,
      error: clearError ? null : (error ?? this.error),
    );
  }
}

final catalogControllerProvider =
    NotifierProvider<CatalogController, CatalogState>(CatalogController.new);

class CatalogController extends Notifier<CatalogState> {
  late final MarketplaceRepository _repository;
  int _generation = 0;

  @override
  CatalogState build() {
    _repository = ref.read(marketplaceRepositoryProvider);
    Future.microtask(loadInitial);
    return const CatalogState(loading: true);
  }

  Future<void> configure({String? query, String? category}) async {
    final next = state.filters.copyWith(
      query: query ?? state.filters.query,
      category: category,
      clearCategory: category == null,
    );
    if (next.query == state.filters.query &&
        next.category == state.filters.category) {
      if (state.products.isEmpty && !state.loading) await loadInitial();
      return;
    }
    state = state.copyWith(filters: next);
    await loadInitial();
  }

  Future<void> search(String query) async {
    final normalized = query.trim();
    if (normalized == state.filters.query) return;
    state = state.copyWith(filters: state.filters.copyWith(query: normalized));
    await loadInitial();
  }

  Future<void> applyFilters(CatalogFilters filters) async {
    state = state.copyWith(filters: filters);
    await loadInitial();
  }

  Future<void> clearFilters() async {
    state = state.copyWith(filters: CatalogFilters(query: state.filters.query));
    await loadInitial();
  }

  Future<void> loadInitial() async {
    final generation = ++_generation;
    state = state.copyWith(
      products: const [],
      loading: true,
      loadingMore: false,
      endReached: false,
      page: -1,
      totalElements: 0,
      clearError: true,
    );
    try {
      final page = await _fetch(0);
      if (generation != _generation) return;
      state = state.copyWith(
        products: page.content,
        loading: false,
        endReached: page.last,
        page: page.page,
        totalElements: page.totalElements,
      );
    } on DioException catch (error) {
      if (generation != _generation) return;
      state = state.copyWith(
        loading: false,
        error: ApiErrorMapper.message(
          error,
          fallback: 'Unable to load marketplace products.',
        ),
      );
    } catch (_) {
      if (generation != _generation) return;
      state = state.copyWith(
        loading: false,
        error: 'Unable to load marketplace products.',
      );
    }
  }

  Future<void> loadNextPage() async {
    if (state.loading || state.loadingMore || state.endReached) return;
    final generation = _generation;
    state = state.copyWith(loadingMore: true, clearError: true);
    try {
      final page = await _fetch(state.page + 1);
      if (generation != _generation) return;
      final seen = state.products.map((product) => product.id).toSet();
      final additions = page.content
          .where((product) => seen.add(product.id))
          .toList(growable: false);
      state = state.copyWith(
        products: [...state.products, ...additions],
        loadingMore: false,
        endReached: page.last,
        page: page.page,
        totalElements: page.totalElements,
      );
    } on DioException catch (error) {
      if (generation != _generation) return;
      state = state.copyWith(
        loadingMore: false,
        error: ApiErrorMapper.message(
          error,
          fallback: 'Unable to load more products.',
        ),
      );
    } catch (_) {
      if (generation != _generation) return;
      state = state.copyWith(
        loadingMore: false,
        error: 'Unable to load more products.',
      );
    }
  }

  Future<CatalogPage> _fetch(int page) {
    final filters = state.filters;
    return _repository.fetchProducts(
      page: page,
      query: filters.query,
      category: filters.category,
      minPrice: filters.minPrice,
      maxPrice: filters.maxPrice,
      inStock: filters.inStock,
      sort: filters.sort,
    );
  }
}
