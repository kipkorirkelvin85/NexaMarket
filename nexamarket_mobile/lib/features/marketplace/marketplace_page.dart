import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_colors.dart';
import '../../app/theme/app_typography.dart';
import 'data/models/catalog_models.dart';
import 'presentation/marketplace_providers.dart';
import 'presentation/widgets/marketplace_header.dart';
import 'presentation/widgets/product_card.dart';

class MarketplacePage extends ConsumerWidget {
  const MarketplacePage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final categories = ref.watch(categoriesProvider);
    final products = ref.watch(homeProductsProvider);
    return Scaffold(
      backgroundColor: AppColors.surface,
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () async {
            ref.invalidate(categoriesProvider);
            ref.invalidate(homeProductsProvider);
            await Future.wait([
              ref.read(categoriesProvider.future),
              ref.read(homeProductsProvider.future),
            ]);
          },
          child: ListView(
            padding: const EdgeInsets.fromLTRB(20, 18, 20, 40),
            children: [
              const MarketplaceHeader(),
              const SizedBox(height: 22),
              _SearchEntry(onTap: () => context.push('/search')),
              const SizedBox(height: 18),
              const _Hero(),
              const SizedBox(height: 30),
              _SectionHeader(
                title: 'Shop by category',
                onTap: () => context.push('/marketplace'),
              ),
              const SizedBox(height: 14),
              categories.when(
                data: (items) => _CategoryStrip(categories: items),
                loading: () => const _LoadingBox(height: 104),
                error: (_, _) => _InlineError(
                  message: 'Categories could not be loaded.',
                  onRetry: () => ref.invalidate(categoriesProvider),
                ),
              ),
              const SizedBox(height: 30),
              _SectionHeader(
                title: 'Fresh from the marketplace',
                onTap: () => context.push('/marketplace'),
              ),
              const SizedBox(height: 14),
              products.when(
                data: (items) => _HomeProductGrid(products: items),
                loading: () => const _LoadingBox(height: 220),
                error: (_, _) => _InlineError(
                  message: 'Products could not be loaded.',
                  onRetry: () => ref.invalidate(homeProductsProvider),
                ),
              ),
              const SizedBox(height: 30),
              Text('Buy. Sell. Earn.', style: AppTypography.sectionTitle),
              const SizedBox(height: 12),
              _OpportunityCard(
                icon: Icons.shopping_bag_outlined,
                title: 'Shop with confidence',
                description:
                    'Discover products from sellers across NexaMarket.',
                onTap: () => context.push('/marketplace'),
              ),
              const SizedBox(height: 10),
              _OpportunityCard(
                icon: Icons.storefront_outlined,
                title: 'Grow as a seller',
                description: 'List products and reach more buyers.',
                onTap: () => context.go('/register?role=SELLER'),
              ),
              const SizedBox(height: 10),
              _OpportunityCard(
                icon: Icons.paid_outlined,
                title: 'Earn as an agent',
                description: 'Promote products and earn commission.',
                onTap: () => context.go('/register?role=AGENT'),
              ),
              const SizedBox(height: 28),
              const _TrustBanner(),
            ],
          ),
        ),
      ),
    );
  }
}

class _SearchEntry extends StatelessWidget {
  const _SearchEntry({required this.onTap});
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      label: 'Search NexaMarket products',
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(14),
        child: const IgnorePointer(
          child: TextField(
            decoration: InputDecoration(
              hintText: 'Search products, sellers or categories',
              prefixIcon: Icon(Icons.search_rounded),
            ),
          ),
        ),
      ),
    );
  }
}

class _Hero extends StatelessWidget {
  const _Hero();

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.fromLTRB(22, 28, 22, 24),
      decoration: BoxDecoration(
        color: AppColors.navy,
        borderRadius: BorderRadius.circular(28),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'BUY. SELL. EARN. TOGETHER.',
            style: TextStyle(
              color: Color(0xFF22C55E),
              fontSize: 11,
              fontWeight: FontWeight.w900,
              letterSpacing: 1.6,
            ),
          ),
          const SizedBox(height: 13),
          const Text(
            'One marketplace. More ways to buy, sell and earn.',
            style: TextStyle(
              color: Colors.white,
              fontSize: 31,
              fontWeight: FontWeight.w900,
              height: 1.08,
              letterSpacing: -.8,
            ),
          ),
          const SizedBox(height: 13),
          const Text(
            'Discover products, grow your business, or earn by connecting people with products they love.',
            style: TextStyle(color: Color(0xFFCBD5E1), height: 1.5),
          ),
          const SizedBox(height: 22),
          FilledButton.icon(
            onPressed: () => context.push('/marketplace'),
            icon: const Icon(Icons.shopping_bag_outlined),
            label: const Text('Start shopping'),
          ),
        ],
      ),
    );
  }
}

class _SectionHeader extends StatelessWidget {
  const _SectionHeader({required this.title, required this.onTap});
  final String title;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Expanded(child: Text(title, style: AppTypography.sectionTitle)),
        TextButton(onPressed: onTap, child: const Text('View all')),
      ],
    );
  }
}

class _CategoryStrip extends StatelessWidget {
  const _CategoryStrip({required this.categories});
  final List<CatalogCategory> categories;

  @override
  Widget build(BuildContext context) {
    if (categories.isEmpty) {
      return const Text('No categories are available yet.');
    }
    return SizedBox(
      height: 112,
      child: ListView.separated(
        scrollDirection: Axis.horizontal,
        itemCount: categories.length,
        separatorBuilder: (_, _) => const SizedBox(width: 10),
        itemBuilder: (context, index) {
          final category = categories[index];
          return SizedBox(
            width: 128,
            child: Card(
              child: InkWell(
                onTap: () => context.push('/categories/${category.slug}'),
                borderRadius: BorderRadius.circular(20),
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(
                        Icons.category_outlined,
                        color: AppColors.primary,
                      ),
                      const Spacer(),
                      Text(
                        category.name,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(
                          color: AppColors.navy,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}

class _HomeProductGrid extends StatelessWidget {
  const _HomeProductGrid({required this.products});
  final List<CatalogProduct> products;

  @override
  Widget build(BuildContext context) {
    if (products.isEmpty) {
      return const Padding(
        padding: EdgeInsets.symmetric(vertical: 28),
        child: Center(child: Text('No products are available yet.')),
      );
    }
    return LayoutBuilder(
      builder: (context, constraints) {
        final columns = constraints.maxWidth < 340 ? 1 : 2;
        return GridView.builder(
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          itemCount: products.length,
          gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
            crossAxisCount: columns,
            crossAxisSpacing: 12,
            mainAxisSpacing: 12,
            mainAxisExtent: 300,
          ),
          itemBuilder: (_, index) => ProductCard(product: products[index]),
        );
      },
    );
  }
}

class _OpportunityCard extends StatelessWidget {
  const _OpportunityCard({
    required this.icon,
    required this.title,
    required this.description,
    required this.onTap,
  });
  final IconData icon;
  final String title;
  final String description;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(20),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Row(
            children: [
              CircleAvatar(
                backgroundColor: AppColors.softGreen,
                foregroundColor: AppColors.primary,
                child: Icon(icon),
              ),
              const SizedBox(width: 13),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      title,
                      style: const TextStyle(fontWeight: FontWeight.w800),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      description,
                      style: const TextStyle(color: AppColors.textSecondary),
                    ),
                  ],
                ),
              ),
              const Icon(Icons.arrow_forward_rounded, color: AppColors.primary),
            ],
          ),
        ),
      ),
    );
  }
}

class _TrustBanner extends StatelessWidget {
  const _TrustBanner();

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: AppColors.softGreen,
        borderRadius: BorderRadius.circular(20),
      ),
      child: const Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(Icons.verified_user_outlined, color: AppColors.primary),
          SizedBox(width: 12),
          Expanded(
            child: Text(
              'Buyer protection and trusted marketplace controls help every transaction feel safer.',
              style: TextStyle(color: AppColors.textBody, height: 1.45),
            ),
          ),
        ],
      ),
    );
  }
}

class _LoadingBox extends StatelessWidget {
  const _LoadingBox({required this.height});
  final double height;

  @override
  Widget build(BuildContext context) => SizedBox(
    height: height,
    child: const Center(child: CircularProgressIndicator()),
  );
}

class _InlineError extends StatelessWidget {
  const _InlineError({required this.message, required this.onRetry});
  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            const Icon(Icons.cloud_off_outlined, color: AppColors.textMuted),
            const SizedBox(width: 10),
            Expanded(child: Text(message)),
            TextButton(onPressed: onRetry, child: const Text('Retry')),
          ],
        ),
      ),
    );
  }
}
