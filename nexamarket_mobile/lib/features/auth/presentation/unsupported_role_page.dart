import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/theme/app_colors.dart';
import '../../../core/auth/auth_controller.dart';
import '../../../core/widgets/nexa_logo.dart';

class UnsupportedRolePage extends ConsumerWidget {
  const UnsupportedRolePage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authControllerProvider);
    final isAdmin = auth.user?.roles.contains('ADMIN') == true;

    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 500),
              child: Column(
                children: [
                  const NexaLogo(),
                  const SizedBox(height: 30),
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(26),
                      child: Column(
                        children: [
                          const Icon(
                            Icons.desktop_windows_outlined,
                            size: 52,
                            color: AppColors.primary,
                          ),
                          const SizedBox(height: 18),
                          Text(
                            isAdmin
                                ? 'Administrator access is web-first'
                                : 'This role is not supported on mobile',
                            textAlign: TextAlign.center,
                            style: Theme.of(context).textTheme.headlineLarge,
                          ),
                          const SizedBox(height: 14),
                          Text(
                            isAdmin
                                ? 'Administrator access is currently available through the NexaMarket web application.'
                                : 'This account does not have a Buyer, Seller, or Agent mobile experience.',
                            textAlign: TextAlign.center,
                            style: const TextStyle(
                              color: AppColors.textSecondary,
                              fontSize: 16,
                              height: 1.55,
                            ),
                          ),
                          const SizedBox(height: 24),
                          OutlinedButton.icon(
                            onPressed: auth.busy
                                ? null
                                : ref
                                      .read(authControllerProvider.notifier)
                                      .logout,
                            icon: const Icon(Icons.logout_rounded),
                            label: const Text('Sign out'),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
