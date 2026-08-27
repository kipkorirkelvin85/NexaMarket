import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import 'models/catalog_models.dart';

final marketplaceRepositoryProvider = Provider<MarketplaceRepository>((ref) {
  return MarketplaceRepository(ApiClient().dio);
});

class MarketplaceRepository {
  const MarketplaceRepository(this._dio);

  final Dio _dio;

  Future<List<CatalogCategory>> fetchCategories() async {
    final response = await _dio.get<List<dynamic>>('/catalog/categories');
    return (response.data ?? const [])
        .whereType<Map>()
        .map(
          (item) => CatalogCategory.fromJson(Map<String, dynamic>.from(item)),
        )
        .where((item) => item.active)
        .toList(growable: false);
  }

  Future<CatalogPage> fetchProducts({
    int page = 0,
    int size = 12,
    String? query,
    String? category,
    double? minPrice,
    double? maxPrice,
    bool? inStock,
    String sort = 'newest',
  }) async {
    final parameters = <String, dynamic>{
      'page': page,
      'size': size,
      'sort': sort,
      'minPrice': minPrice,
      'maxPrice': maxPrice,
      'inStock': inStock,
    };
    if (query != null && query.trim().isNotEmpty) {
      parameters['q'] = query.trim();
    }
    if (category != null && category.trim().isNotEmpty) {
      parameters['category'] = category.trim();
    }
    final response = await _dio.get<Map<String, dynamic>>(
      '/catalog/products/page',
      queryParameters: parameters,
    );
    return CatalogPage.fromJson(response.data ?? const {});
  }

  Future<CatalogProduct> fetchProduct(String slug) async {
    final response = await _dio.get<Map<String, dynamic>>(
      '/catalog/products/${Uri.encodeComponent(slug)}',
    );
    return CatalogProduct.fromJson(response.data ?? const {});
  }
}
