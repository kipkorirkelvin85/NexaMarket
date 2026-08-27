import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/auth/auth_controller.dart';
import '../../../../core/auth/auth_state.dart';
import '../../../../core/auth/session_route_resolver.dart';
import '../../../../core/widgets/nexa_logo.dart';

class MarketplaceHeader extends ConsumerWidget {
  const MarketplaceHeader({this.showBack = false, super.key});
  final bool showBack;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authControllerProvider);
    return Row(
      children: [
        if (showBack) ...[
          IconButton(
            onPressed: context.canPop() ? context.pop : () => context.go('/'),
            tooltip: 'Back',
            icon: const Icon(Icons.arrow_back_rounded),
          ),
          const SizedBox(width: 4),
        ],
        const Expanded(child: NexaLogo()),
        if (auth.status == AuthStatus.authenticated)
          PopupMenuButton<String>(
            tooltip: 'Account menu',
            onSelected: (value) {
              if (value == 'logout') {
                ref.read(authControllerProvider.notifier).logout();
              } else {
                context.go(
                  resolveMobileSessionRoute(auth.route, auth.user?.roles),
                );
              }
            },
            itemBuilder: (_) => const [
              PopupMenuItem(
                value: 'account',
                child: ListTile(
                  leading: Icon(Icons.account_circle_outlined),
                  title: Text('My account'),
                  contentPadding: EdgeInsets.zero,
                ),
              ),
              PopupMenuItem(
                value: 'logout',
                child: ListTile(
                  leading: Icon(Icons.logout_rounded),
                  title: Text('Logout'),
                  contentPadding: EdgeInsets.zero,
                ),
              ),
            ],
            child: const Padding(
              padding: EdgeInsets.symmetric(horizontal: 10, vertical: 8),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.account_circle_outlined, size: 20),
                  SizedBox(width: 6),
                  Text('Account'),
                ],
              ),
            ),
          )
        else
          TextButton(
            onPressed: () => context.go('/login'),
            child: const Text('Sign in'),
          ),
      ],
    );
  }
}
