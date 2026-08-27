import 'package:flutter/material.dart';

import '../../../../app/theme/app_colors.dart';
import '../../../../core/api/media_url_resolver.dart';

class ProductImage extends StatelessWidget {
  const ProductImage({
    required this.imageUrl,
    required this.semanticLabel,
    this.fit = BoxFit.cover,
    super.key,
  });

  final String? imageUrl;
  final String semanticLabel;
  final BoxFit fit;

  @override
  Widget build(BuildContext context) {
    final resolved = MediaUrlResolver.resolve(imageUrl);
    if (resolved == null) return const _ProductPlaceholder();
    return Semantics(
      image: true,
      label: semanticLabel,
      child: Image.network(
        resolved,
        fit: fit,
        width: double.infinity,
        height: double.infinity,
        frameBuilder: (context, child, frame, syncLoaded) {
          if (syncLoaded || frame != null) return child;
          return const _ProductPlaceholder(loading: true);
        },
        errorBuilder: (_, _, _) => const _ProductPlaceholder(),
      ),
    );
  }
}

class _ProductPlaceholder extends StatelessWidget {
  const _ProductPlaceholder({this.loading = false});

  final bool loading;

  @override
  Widget build(BuildContext context) {
    return ColoredBox(
      color: AppColors.background,
      child: Center(
        child: loading
            ? const SizedBox.square(
                dimension: 24,
                child: CircularProgressIndicator(strokeWidth: 2),
              )
            : const Icon(
                Icons.inventory_2_outlined,
                size: 38,
                color: AppColors.textMuted,
              ),
      ),
    );
  }
}
