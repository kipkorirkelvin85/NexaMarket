import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/theme/app_colors.dart';
import '../../../core/auth/auth_controller.dart';
import '../../../core/widgets/nexa_logo.dart';

class VerificationStatePage extends ConsumerWidget {
  const VerificationStatePage({
    required this.role,
    required this.rejected,
    super.key,
  });

  final String role;
  final bool rejected;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authControllerProvider);
    final roleLabel = '${role[0]}${role.substring(1).toLowerCase()}';

    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 520),
              child: Column(
                children: [
                  const NexaLogo(),
                  const SizedBox(height: 30),
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(26),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Icon(
                            rejected
                                ? Icons.gpp_maybe_outlined
                                : Icons.schedule_rounded,
                            size: 52,
                            color: rejected
                                ? AppColors.error
                                : AppColors.warningDark,
                          ),
                          const SizedBox(height: 18),
                          Text(
                            '$roleLabel verification'.toUpperCase(),
                            textAlign: TextAlign.center,
                            style: const TextStyle(
                              color: AppColors.primary,
                              fontSize: 12,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 1.7,
                            ),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            rejected
                                ? 'Verification needs attention'
                                : 'Your profile is under review',
                            textAlign: TextAlign.center,
                            style: Theme.of(context).textTheme.headlineLarge,
                          ),
                          const SizedBox(height: 14),
                          Text(
                            rejected
                                ? 'NexaMarket did not approve this profile. Re-application and dispute options will be expanded later.'
                                : 'An administrator must verify your profile before dashboard access is unlocked. Check again after approval.',
                            textAlign: TextAlign.center,
                            style: const TextStyle(
                              color: AppColors.textSecondary,
                              fontSize: 16,
                              height: 1.55,
                            ),
                          ),
                          const SizedBox(height: 24),
                          FilledButton.icon(
                            onPressed: auth.busy
                                ? null
                                : ref
                                      .read(authControllerProvider.notifier)
                                      .refreshSessionRoute,
                            icon: const Icon(Icons.refresh_rounded),
                            label: Text(
                              auth.busy ? 'Checking status…' : 'Check status',
                            ),
                          ),
                          const SizedBox(height: 10),
                          OutlinedButton(
                            onPressed: auth.busy
                                ? null
                                : ref
                                      .read(authControllerProvider.notifier)
                                      .logout,
                            child: const Text('Sign out'),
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
