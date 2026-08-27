import 'package:flutter/material.dart';

import '../../app/theme/app_colors.dart';

class MessageBanner extends StatelessWidget {
  const MessageBanner({
    required this.message,
    super.key,
    this.icon = Icons.error_outline_rounded,
    this.backgroundColor = AppColors.softRed,
    this.foregroundColor = AppColors.error,
    this.borderColor = const Color(0xFFFECACA),
    this.action,
  });

  final String message;
  final IconData icon;
  final Color backgroundColor;
  final Color foregroundColor;
  final Color borderColor;
  final Widget? action;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: backgroundColor,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: borderColor),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: foregroundColor, size: 21),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              message,
              style: TextStyle(
                color: foregroundColor,
                fontWeight: FontWeight.w600,
                height: 1.4,
              ),
            ),
          ),
          if (action != null) ...[const SizedBox(width: 8), action!],
        ],
      ),
    );
  }
}
