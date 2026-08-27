import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/theme/app_colors.dart';
import '../../../core/auth/auth_controller.dart';
import '../../../core/auth/auth_state.dart';
import '../../../core/widgets/message_banner.dart';
import '../../../core/widgets/nexa_logo.dart';

class SessionUnavailablePage extends ConsumerWidget {
  const SessionUnavailablePage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authControllerProvider);
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 500),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Center(child: NexaLogo()),
                  const SizedBox(height: 30),
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(24),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const Icon(
                            Icons.cloud_off_outlined,
                            size: 52,
                            color: AppColors.textSecondary,
                          ),
                          const SizedBox(height: 18),
                          Text(
                            'We could not verify your session',
                            textAlign: TextAlign.center,
                            style: Theme.of(context).textTheme.headlineLarge,
                          ),
                          const SizedBox(height: 14),
                          const Text(
                            'Your saved credentials have not been removed. Reconnect and try again.',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              color: AppColors.textSecondary,
                              fontSize: 16,
                              height: 1.5,
                            ),
                          ),
                          if (auth.message != null) ...[
                            const SizedBox(height: 18),
                            MessageBanner(message: auth.message!),
                          ],
                          const SizedBox(height: 22),
                          FilledButton.icon(
                            onPressed: auth.status == AuthStatus.restoring
                                ? null
                                : ref
                                      .read(authControllerProvider.notifier)
                                      .restoreSession,
                            icon: const Icon(Icons.refresh_rounded),
                            label: const Text('Try again'),
                          ),
                          const SizedBox(height: 10),
                          TextButton(
                            onPressed: auth.busy
                                ? null
                                : ref
                                      .read(authControllerProvider.notifier)
                                      .logout,
                            child: const Text('Sign out on this device'),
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
