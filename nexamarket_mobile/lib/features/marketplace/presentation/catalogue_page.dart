import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../app/theme/app_colors.dart';
import '../../marketplace/data/models/catalog_models.dart';
import 'marketplace_providers.dart';
import 'widgets/marketplace_header.dart';
import 'widgets/product_card.dart';

class CataloguePage extends ConsumerStatefulWidget {
  const CataloguePage({this.initialQuery, this.categorySlug, super.key});

  final String? initialQuery;
  final String? categorySlug;

  @override
  ConsumerState<CataloguePage> createState() => _CataloguePageState();
}

class _CataloguePageState extends ConsumerState<CataloguePage> {
  late final TextEditingController _searchController;
  late final ScrollController _scrollController;

  @override
  void initState() {
    super.initState();
    _searchController = TextEditingController(text: widget.initialQuery ?? '');
    _scrollController = ScrollController()..addListener(_onScroll);
    WidgetsBinding.instance.addPostFrameCallback((_) => _configure());
  }

  @override
  void didUpdateWidget(covariant CataloguePage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.initialQuery != widget.initialQuery ||
        oldWidget.categorySlug != widget.categorySlug) {
      _searchController.text = widget.initialQuery ?? '';
      WidgetsBinding.instance.addPostFrameCallback((_) => _configure());
    }
  }

  void _configure() {
    if (!mounted) return;
    ref
        .read(catalogControllerProvider.notifier)
        .configure(
          query: widget.initialQuery ?? '',
          category: widget.categorySlug,
        );
  }

  void _onScroll() {
    if (_scrollController.position.extentAfter < 420) {
      ref.read(catalogControllerProvider.notifier).loadNextPage();
    }
  }

  @override
  void dispose() {
    _searchController.dispose();
    _scrollController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(catalogControllerProvider);
    final categoryLabel = _label(widget.categorySlug);
    return Scaffold(
      backgroundColor: AppColors.background,
      body: SafeArea(
        child: CustomScrollView(
          controller: _scrollController,
          slivers: [
            SliverPadding(
              padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
              sliver: SliverList.list(
                children: [
                  const MarketplaceHeader(showBack: true),
                  const SizedBox(height: 22),
                  Text(
                    categoryLabel ?? 'Explore products',
                    style: Theme.of(context).textTheme.headlineLarge,
                  ),
                  const SizedBox(height: 8),
                  Text(
                    categoryLabel == null
                        ? 'Search and filter the live NexaMarket catalogue.'
                        : 'Browse live products in $categoryLabel.',
                    style: const TextStyle(color: AppColors.textSecondary),
                  ),
                  const SizedBox(height: 18),
                  TextField(
                    controller: _searchController,
                    textInputAction: TextInputAction.search,
                    onSubmitted: _search,
                    decoration: InputDecoration(
                      hintText: 'Search products, sellers or categories',
                      prefixIcon: const Icon(Icons.search_rounded),
                      suffixIcon: _searchController.text.isEmpty
                          ? null
                          : IconButton(
                              tooltip: 'Clear search',
                              onPressed: () {
                                _searchController.clear();
                                setState(() {});
                                _search('');
                              },
                              icon: const Icon(Icons.close_rounded),
                            ),
                    ),
                    onChanged: (_) => setState(() {}),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      OutlinedButton.icon(
                        style: OutlinedButton.styleFrom(
                          minimumSize: const Size(0, 52),
                        ),
                        onPressed: () => _showFilters(state.filters),
                        icon: const Icon(Icons.tune_rounded),
                        label: Text(
                          state.filters.activeCount == 0
                              ? 'Filters'
                              : 'Filters (${state.filters.activeCount})',
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Text(
                          state.loading
                              ? 'Loading products…'
                              : '${state.totalElements} product${state.totalElements == 1 ? '' : 's'}',
                          textAlign: TextAlign.end,
                          style: const TextStyle(color: AppColors.textMuted),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 18),
                ],
              ),
            ),
            if (state.loading)
              const SliverFillRemaining(
                hasScrollBody: false,
                child: Center(child: CircularProgressIndicator()),
              )
            else if (state.products.isEmpty)
              SliverFillRemaining(
                hasScrollBody: false,
                child: _EmptyOrError(
                  error: state.error,
                  onRetry: ref
                      .read(catalogControllerProvider.notifier)
                      .loadInitial,
                  onClear:
                      state.filters.activeCount > 0 ||
                          state.filters.query.isNotEmpty
                      ? ref
                            .read(catalogControllerProvider.notifier)
                            .clearFilters
                      : null,
                ),
              )
            else ...[
              SliverPadding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                sliver: SliverGrid(
                  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                    crossAxisCount: MediaQuery.sizeOf(context).width < 340
                        ? 1
                        : 2,
                    crossAxisSpacing: 12,
                    mainAxisSpacing: 12,
                    mainAxisExtent: 300,
                  ),
                  delegate: SliverChildBuilderDelegate(
                    (_, index) => ProductCard(product: state.products[index]),
                    childCount: state.products.length,
                  ),
                ),
              ),
              SliverToBoxAdapter(
                child: Padding(
                  padding: const EdgeInsets.symmetric(vertical: 24),
                  child: Center(
                    child: state.loadingMore
                        ? const CircularProgressIndicator()
                        : state.error != null
                        ? TextButton.icon(
                            onPressed: ref
                                .read(catalogControllerProvider.notifier)
                                .loadNextPage,
                            icon: const Icon(Icons.refresh_rounded),
                            label: const Text('Retry loading more'),
                          )
                        : state.endReached
                        ? const Text(
                            'You have reached the end.',
                            style: TextStyle(color: AppColors.textMuted),
                          )
                        : const SizedBox.shrink(),
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }

  void _search(String value) {
    final query = value.trim();
    if (widget.categorySlug == null) {
      context.go(
        query.isEmpty
            ? '/marketplace'
            : '/search?q=${Uri.encodeQueryComponent(query)}',
      );
    } else {
      ref.read(catalogControllerProvider.notifier).search(query);
    }
  }

  Future<void> _showFilters(CatalogFilters filters) async {
    final categories = await ref
        .read(categoriesProvider.future)
        .catchError((_) => <CatalogCategory>[]);
    if (!mounted) return;
    final selected = await showModalBottomSheet<CatalogFilters>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      builder: (_) => _FilterSheet(filters: filters, categories: categories),
    );
    if (selected != null) {
      await ref.read(catalogControllerProvider.notifier).applyFilters(selected);
    }
  }
}

class _EmptyOrError extends StatelessWidget {
  const _EmptyOrError({
    required this.error,
    required this.onRetry,
    required this.onClear,
  });
  final String? error;
  final VoidCallback onRetry;
  final VoidCallback? onClear;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.all(28),
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(
            error == null ? Icons.search_off_rounded : Icons.cloud_off_outlined,
            size: 54,
            color: AppColors.textMuted,
          ),
          const SizedBox(height: 14),
          Text(
            error ?? 'No products found.',
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 8),
          Text(
            error == null
                ? 'Try another search or category.'
                : 'Check your connection and try again.',
            textAlign: TextAlign.center,
            style: const TextStyle(color: AppColors.textSecondary),
          ),
          const SizedBox(height: 18),
          if (error != null)
            FilledButton.icon(
              onPressed: onRetry,
              icon: const Icon(Icons.refresh_rounded),
              label: const Text('Retry'),
            )
          else if (onClear != null)
            OutlinedButton(
              onPressed: onClear,
              child: const Text('Clear filters'),
            ),
        ],
      ),
    );
  }
}

enum _StockFilter { all, available, unavailable }

class _FilterSheet extends StatefulWidget {
  const _FilterSheet({required this.filters, required this.categories});
  final CatalogFilters filters;
  final List<CatalogCategory> categories;

  @override
  State<_FilterSheet> createState() => _FilterSheetState();
}

class _FilterSheetState extends State<_FilterSheet> {
  late String? _category;
  late String _sort;
  late _StockFilter _stock;
  late final TextEditingController _minimum;
  late final TextEditingController _maximum;

  @override
  void initState() {
    super.initState();
    _category = widget.filters.category;
    _sort = widget.filters.sort;
    _stock = switch (widget.filters.inStock) {
      true => _StockFilter.available,
      false => _StockFilter.unavailable,
      null => _StockFilter.all,
    };
    _minimum = TextEditingController(
      text: widget.filters.minPrice?.toString() ?? '',
    );
    _maximum = TextEditingController(
      text: widget.filters.maxPrice?.toString() ?? '',
    );
  }

  @override
  void dispose() {
    _minimum.dispose();
    _maximum.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.fromLTRB(
        20,
        18,
        20,
        MediaQuery.viewInsetsOf(context).bottom + 24,
      ),
      child: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              children: [
                const Expanded(
                  child: Text(
                    'Filter products',
                    style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
                  ),
                ),
                IconButton(
                  onPressed: Navigator.of(context).pop,
                  tooltip: 'Close filters',
                  icon: const Icon(Icons.close_rounded),
                ),
              ],
            ),
            const SizedBox(height: 16),
            DropdownButtonFormField<String?>(
              initialValue: _category,
              decoration: const InputDecoration(labelText: 'Category'),
              items: [
                const DropdownMenuItem(
                  value: null,
                  child: Text('All categories'),
                ),
                ...widget.categories.map(
                  (category) => DropdownMenuItem(
                    value: category.slug,
                    child: Text(category.name),
                  ),
                ),
              ],
              onChanged: (value) => setState(() => _category = value),
            ),
            const SizedBox(height: 14),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _minimum,
                    keyboardType: const TextInputType.numberWithOptions(
                      decimal: true,
                    ),
                    decoration: const InputDecoration(
                      labelText: 'Minimum price',
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: TextField(
                    controller: _maximum,
                    keyboardType: const TextInputType.numberWithOptions(
                      decimal: true,
                    ),
                    decoration: const InputDecoration(
                      labelText: 'Maximum price',
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 18),
            const Text(
              'Availability',
              style: TextStyle(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 8),
            SegmentedButton<_StockFilter>(
              segments: const [
                ButtonSegment(value: _StockFilter.all, label: Text('All')),
                ButtonSegment(
                  value: _StockFilter.available,
                  label: Text('In stock'),
                ),
                ButtonSegment(
                  value: _StockFilter.unavailable,
                  label: Text('Out'),
                ),
              ],
              selected: {_stock},
              onSelectionChanged: (value) =>
                  setState(() => _stock = value.first),
            ),
            const SizedBox(height: 18),
            DropdownButtonFormField<String>(
              initialValue: _sort,
              decoration: const InputDecoration(labelText: 'Sort by'),
              items: const [
                DropdownMenuItem(value: 'newest', child: Text('Newest')),
                DropdownMenuItem(
                  value: 'price_asc',
                  child: Text('Price: low to high'),
                ),
                DropdownMenuItem(
                  value: 'price_desc',
                  child: Text('Price: high to low'),
                ),
                DropdownMenuItem(value: 'name', child: Text('Name')),
              ],
              onChanged: (value) => setState(() => _sort = value ?? 'newest'),
            ),
            const SizedBox(height: 22),
            FilledButton(onPressed: _apply, child: const Text('Apply filters')),
            const SizedBox(height: 8),
            TextButton(
              onPressed: () => Navigator.pop(
                context,
                CatalogFilters(query: widget.filters.query),
              ),
              child: const Text('Reset filters'),
            ),
          ],
        ),
      ),
    );
  }

  void _apply() {
    final min = _minimum.text.trim().isEmpty
        ? null
        : double.tryParse(_minimum.text.trim());
    final max = _maximum.text.trim().isEmpty
        ? null
        : double.tryParse(_maximum.text.trim());
    if ((_minimum.text.trim().isNotEmpty && min == null) ||
        (_maximum.text.trim().isNotEmpty && max == null) ||
        (min != null && min < 0) ||
        (max != null && max < 0) ||
        (min != null && max != null && min > max)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Enter a valid price range.')),
      );
      return;
    }
    Navigator.pop(
      context,
      CatalogFilters(
        query: widget.filters.query,
        category: _category,
        minPrice: min,
        maxPrice: max,
        inStock: switch (_stock) {
          _StockFilter.available => true,
          _StockFilter.unavailable => false,
          _StockFilter.all => null,
        },
        sort: _sort,
      ),
    );
  }
}

String? _label(String? slug) {
  if (slug == null || slug.isEmpty) return null;
  return slug
      .split('-')
      .where((part) => part.isNotEmpty)
      .map((part) => '${part[0].toUpperCase()}${part.substring(1)}')
      .join(' ');
}
