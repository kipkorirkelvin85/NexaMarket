import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/auth/auth_controller.dart';
import '../../core/widgets/message_banner.dart';
import '../auth/presentation/widgets/auth_shell.dart';

class AgentOnboardingPage extends ConsumerStatefulWidget {
  const AgentOnboardingPage({super.key});

  @override
  ConsumerState<AgentOnboardingPage> createState() =>
      _AgentOnboardingPageState();
}

class _AgentOnboardingPageState extends ConsumerState<AgentOnboardingPage> {
  final _formKey = GlobalKey<FormState>();
  final _displayName = TextEditingController();
  final _phone = TextEditingController();
  final _city = TextEditingController();

  @override
  void dispose() {
    _displayName.dispose();
    _phone.dispose();
    _city.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    await ref
        .read(authControllerProvider.notifier)
        .onboardAgent(
          displayName: _displayName.text,
          phoneNumber: _phone.text,
          city: _city.text,
        );
  }

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authControllerProvider);
    return AuthShell(
      eyebrow: 'Agent onboarding',
      title: 'Create your earning identity',
      description: 'NexaMarket generates your unique agent code after onboarding. Admin verification unlocks your Agent dashboard.',
      child: Form(
        key: _formKey,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            if (auth.message != null) ...[
              MessageBanner(message: auth.message!),
              const SizedBox(height: 16),
            ],
            _field(_displayName, 'Display name', hint: 'Hillary Deals'),
            const SizedBox(height: 14),
            _field(_phone, 'Phone number', keyboardType: TextInputType.phone),
            const SizedBox(height: 14),
            _field(_city, 'City', isLast: true),
            const SizedBox(height: 22),
            FilledButton(
              onPressed: auth.busy ? null : _submit,
              child: auth.busy
                  ? const SizedBox(
                      width: 21,
                      height: 21,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : const Text('Submit agent profile'),
            ),
            const SizedBox(height: 10),
            TextButton(
              onPressed: auth.busy
                  ? null
                  : ref.read(authControllerProvider.notifier).logout,
              child: const Text('Sign out'),
            ),
          ],
        ),
      ),
    );
  }

  Widget _field(
    TextEditingController controller,
    String label, {
    String? hint,
    TextInputType? keyboardType,
    bool isLast = false,
  }) {
    return TextFormField(
      controller: controller,
      enabled: !ref.watch(authControllerProvider).busy,
      keyboardType: keyboardType,
      textCapitalization: keyboardType == null
          ? TextCapitalization.words
          : TextCapitalization.none,
      textInputAction: isLast ? TextInputAction.done : TextInputAction.next,
      onFieldSubmitted: isLast ? (_) => _submit() : null,
      decoration: InputDecoration(labelText: label, hintText: hint),
      validator: (value) => value == null || value.trim().isEmpty
          ? 'Enter ${label.toLowerCase()}'
          : null,
    );
  }
}
