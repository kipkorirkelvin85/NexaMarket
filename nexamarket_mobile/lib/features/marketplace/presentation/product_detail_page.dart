import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import '../../../app/theme/app_colors.dart';
import '../../../core/formatters/price_formatter.dart';
import '../data/models/catalog_models.dart';
import 'marketplace_providers.dart';
import 'widgets/marketplace_header.dart';
import 'widgets/product_image.dart';

class ProductDetailPage extends ConsumerWidget {
  const ProductDetailPage({required this.slug, super.key});
  final String slug;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final product = ref.watch(productDetailProvider(slug));
    return Scaffold(
      backgroundColor: AppColors.surface,
      body: SafeArea(
        child: product.when(
          loading: () => const _DetailLoading(),
          error: (_, _) => _DetailError(
            onRetry: () => ref.invalidate(productDetailProvider(slug)),
          ),
          data: (item) => _DetailContent(product: item),
        ),
      ),
    );
  }
}

class _DetailContent extends StatelessWidget {
  const _DetailContent({required this.product});
  final CatalogProduct product;

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 16, 20, 40),
      children: [
        const MarketplaceHeader(showBack: true),
        const SizedBox(height: 18),
        _Gallery(product: product),
        const SizedBox(height: 22),
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    product.categoryName.toUpperCase(),
                    style: const TextStyle(
                      color: AppColors.primary,
                      fontSize: 11,
                      fontWeight: FontWeight.w900,
                      letterSpacing: 1,
                    ),
                  ),
                  const SizedBox(height: 7),
                  Text(
                    product.name,
                    style: Theme.of(context).textTheme.headlineLarge,
                  ),
                ],
              ),
            ),
            if (product.shareUrl != null && product.shareUrl!.isNotEmpty)
              IconButton.filledTonal(
                onPressed: () => _share(product),
                tooltip: 'Share product',
                icon: const Icon(Icons.share_outlined),
              ),
          ],
        ),
        const SizedBox(height: 14),
        Text(
          PriceFormatter.kes(product.price),
          style: const TextStyle(
            color: AppColors.navy,
            fontSize: 28,
            fontWeight: FontWeight.w900,
          ),
        ),
        const SizedBox(height: 16),
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            _InfoChip(
              icon: product.inStock ? Icons.check_circle_outline : Icons.block,
              label: product.inStock
                  ? '${product.availableQuantity} available'
                  : 'Out of stock',
              positive: product.inStock,
            ),
            if (product.fulfillmentType.isNotEmpty)
              _InfoChip(
                icon: Icons.local_shipping_outlined,
                label: _humanize(product.fulfillmentType),
              ),
          ],
        ),
        const SizedBox(height: 20),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(17),
            child: Row(
              children: [
                const CircleAvatar(
                  backgroundColor: AppColors.softGreen,
                  foregroundColor: AppColors.primary,
                  child: Icon(Icons.storefront_outlined),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text(
                        'Sold by',
                        style: TextStyle(
                          color: AppColors.textMuted,
                          fontSize: 12,
                        ),
                      ),
                      const SizedBox(height: 3),
                      Text(
                        product.sellerName,
                        style: const TextStyle(fontWeight: FontWeight.w800),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
        if (product.description.isNotEmpty) ...[
          const SizedBox(height: 26),
          const _SectionTitle('Product description'),
          const SizedBox(height: 10),
          Text(
            product.description,
            style: const TextStyle(color: AppColors.textBody, height: 1.6),
          ),
        ],
        if (product.attributes.isNotEmpty) ...[
          const SizedBox(height: 26),
          const _SectionTitle('Product details'),
          const SizedBox(height: 10),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                children: product.attributes.entries
                    .map((entry) => _AttributeRow(entry: entry))
                    .toList(growable: false),
              ),
            ),
          ),
        ],
        if (product.variants.isNotEmpty) ...[
          const SizedBox(height: 26),
          const _SectionTitle('Available options'),
          const SizedBox(height: 10),
          ...product.variants.map(
            (variant) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: _VariantCard(variant: variant),
            ),
          ),
        ],
        const SizedBox(height: 16),
        Container(
          padding: const EdgeInsets.all(17),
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
                  'Buyer protection supports eligible purchases made through NexaMarket.',
                  style: TextStyle(height: 1.45),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Future<void> _share(CatalogProduct product) {
    return SharePlus.instance.share(
      ShareParams(
        subject: product.name,
        text:
            '${product.name} — ${PriceFormatter.kes(product.price)}\n${product.shareUrl}',
      ),
    );
  }
}

class _Gallery extends StatefulWidget {
  const _Gallery({required this.product});
  final CatalogProduct product;

  @override
  State<_Gallery> createState() => _GalleryState();
}

class _GalleryState extends State<_Gallery> {
  int _index = 0;

  @override
  Widget build(BuildContext context) {
    final images = widget.product.imageUrls.isEmpty
        ? const <String?>[null]
        : widget.product.imageUrls.cast<String?>();
    return Column(
      children: [
        ClipRRect(
          borderRadius: BorderRadius.circular(22),
          child: AspectRatio(
            aspectRatio: 1.12,
            child: PageView.builder(
              itemCount: images.length,
              onPageChanged: (value) => setState(() => _index = value),
              itemBuilder: (_, index) => ProductImage(
                imageUrl: images[index],
                semanticLabel: '${widget.product.name} image ${index + 1}',
              ),
            ),
          ),
        ),
        if (images.length > 1) ...[
          const SizedBox(height: 10),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(
              images.length,
              (index) => AnimatedContainer(
                duration: const Duration(milliseconds: 180),
                width: index == _index ? 20 : 7,
                height: 7,
                margin: const EdgeInsets.symmetric(horizontal: 3),
                decoration: BoxDecoration(
                  color: index == _index ? AppColors.primary : AppColors.border,
                  borderRadius: BorderRadius.circular(99),
                ),
              ),
            ),
          ),
        ],
      ],
    );
  }
}

class _InfoChip extends StatelessWidget {
  const _InfoChip({
    required this.icon,
    required this.label,
    this.positive = true,
  });
  final IconData icon;
  final String label;
  final bool positive;

  @override
  Widget build(BuildContext context) {
    return Chip(
      avatar: Icon(
        icon,
        size: 17,
        color: positive ? AppColors.primary : AppColors.error,
      ),
      label: Text(label),
      backgroundColor: positive ? AppColors.softGreen : AppColors.softRed,
      side: BorderSide.none,
    );
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle(this.text);
  final String text;

  @override
  Widget build(BuildContext context) {
    return Text(
      text,
      style: const TextStyle(fontSize: 19, fontWeight: FontWeight.w900),
    );
  }
}

class _AttributeRow extends StatelessWidget {
  const _AttributeRow({required this.entry});
  final MapEntry<String, String> entry;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 8),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(
            child: Text(
              _humanize(entry.key),
              style: const TextStyle(color: AppColors.textMuted),
            ),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Text(
              entry.value,
              textAlign: TextAlign.end,
              style: const TextStyle(fontWeight: FontWeight.w700),
            ),
          ),
        ],
      ),
    );
  }
}

class _VariantCard extends StatelessWidget {
  const _VariantCard({required this.variant});
  final CatalogVariant variant;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    variant.name,
                    style: const TextStyle(fontWeight: FontWeight.w800),
                  ),
                ),
                Text(
                  PriceFormatter.kes(variant.price),
                  style: const TextStyle(fontWeight: FontWeight.w900),
                ),
              ],
            ),
            const SizedBox(height: 7),
            Text(
              'SKU ${variant.sku} · ${variant.availableQuantity} available',
              style: const TextStyle(color: AppColors.textMuted, fontSize: 12),
            ),
            if (variant.attributes.isNotEmpty) ...[
              const SizedBox(height: 7),
              Text(
                variant.attributes.entries
                    .map((e) => '${_humanize(e.key)}: ${e.value}')
                    .join(' · '),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 12,
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _DetailLoading extends StatelessWidget {
  const _DetailLoading();

  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding: EdgeInsets.fromLTRB(20, 16, 20, 40),
      child: Column(
        children: [
          MarketplaceHeader(showBack: true),
          Spacer(),
          CircularProgressIndicator(),
          SizedBox(height: 12),
          Text('Loading product details…'),
          Spacer(),
        ],
      ),
    );
  }
}

class _DetailError extends StatelessWidget {
  const _DetailError({required this.onRetry});
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(20, 16, 20, 40),
      child: Column(
        children: [
          const MarketplaceHeader(showBack: true),
          const Spacer(),
          const Icon(
            Icons.cloud_off_outlined,
            size: 54,
            color: AppColors.textMuted,
          ),
          const SizedBox(height: 14),
          const Text(
            'Product details could not be loaded.',
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: 18),
          FilledButton.icon(
            onPressed: onRetry,
            icon: const Icon(Icons.refresh_rounded),
            label: const Text('Retry'),
          ),
          const Spacer(),
        ],
      ),
    );
  }
}

String _humanize(String value) {
  final spaced = value
      .replaceAll('_', ' ')
      .replaceAllMapped(
        RegExp(r'([a-z])([A-Z])'),
        (match) => '${match.group(1)} ${match.group(2)}',
      );
  if (spaced.isEmpty) return spaced;
  return '${spaced[0].toUpperCase()}${spaced.substring(1).toLowerCase()}';
}
