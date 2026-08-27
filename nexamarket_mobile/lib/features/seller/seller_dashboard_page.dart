import 'package:flutter/material.dart';

import '../../core/widgets/role_workspace_page.dart';

class SellerDashboardPage extends StatelessWidget {
  const SellerDashboardPage({super.key});

  @override
  Widget build(BuildContext context) {
    return const RoleWorkspacePage(
      eyebrow: 'Seller dashboard',
      title: 'Welcome back',
      description: 'Your verified Seller workspace is ready. Product management remains part of a later marketplace phase.',
      icon: Icons.storefront_outlined,
    );
  }
}
