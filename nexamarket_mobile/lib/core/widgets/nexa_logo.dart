import 'package:flutter/material.dart';

import '../../app/theme/app_colors.dart';

class NexaLogo extends StatelessWidget {
  const NexaLogo({super.key, this.inverse = false});

  final bool inverse;

  @override
  Widget build(BuildContext context) {
    final mainColor = inverse ? Colors.white : AppColors.navy;
    final mutedColor = inverse ? Colors.white70 : AppColors.textMuted;

    return Semantics(
      label: 'NexaMarket — Buy. Sell. Earn. Together.',
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Stack(
            clipBehavior: Clip.none,
            children: [
              Container(
                width: 42,
                height: 42,
                decoration: BoxDecoration(
                  color: AppColors.primary,
                  borderRadius: BorderRadius.circular(13),
                ),
                child: const Icon(
                  Icons.shopping_bag_outlined,
                  color: Colors.white,
                  size: 23,
                ),
              ),
              const Positioned(
                right: -3,
                bottom: -3,
                child: CircleAvatar(
                  radius: 9,
                  backgroundColor: Colors.white,
                  child: Icon(
                    Icons.trending_up_rounded,
                    size: 14,
                    color: AppColors.primary,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(width: 12),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              RichText(
                text: TextSpan(
                  style: TextStyle(
                    color: mainColor,
                    fontSize: 18,
                    fontWeight: FontWeight.w900,
                    letterSpacing: -0.6,
                  ),
                  children: const [
                    TextSpan(text: 'NEXA'),
                    TextSpan(
                      text: 'MARKET',
                      style: TextStyle(color: AppColors.primary),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 3),
              Text(
                'BUY. SELL. EARN. TOGETHER.',
                style: TextStyle(
                  color: mutedColor,
                  fontSize: 8,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 1.6,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
