import 'package:flutter/material.dart';

import '../../core/widgets/role_workspace_page.dart';

class AgentDashboardPage extends StatelessWidget {
  const AgentDashboardPage({super.key});

  @override
  Widget build(BuildContext context) {
    return const RoleWorkspacePage(
      eyebrow: 'Agent dashboard',
      title: 'Welcome back',
      description: 'Your verified Agent workspace is ready. Promotion and wallet tools remain part of a later phase.',
      icon: Icons.paid_outlined,
    );
  }
}
