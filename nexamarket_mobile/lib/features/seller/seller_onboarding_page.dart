import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/auth/auth_controller.dart';
import '../../core/widgets/message_banner.dart';
import '../auth/presentation/widgets/auth_shell.dart';

class SellerOnboardingPage extends ConsumerStatefulWidget {
  const SellerOnboardingPage({super.key});

  @override
  ConsumerState<SellerOnboardingPage> createState() =>
      _SellerOnboardingPageState();
}

class _SellerOnboardingPageState extends ConsumerState<SellerOnboardingPage> {
  final _formKey = GlobalKey<FormState>();
  final _businessName = TextEditingController();
  final _description = TextEditingController();
  final _phone = TextEditingController();
  final _country = TextEditingController(text: 'Kenya');
  final _city = TextEditingController();
  final _address = TextEditingController();

  @override
  void dispose() {
    _businessName.dispose();
    _description.dispose();
    _phone.dispose();
    _country.dispose();
    _city.dispose();
    _address.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    await ref
        .read(authControllerProvider.notifier)
        .onboardSeller(
          businessName: _businessName.text,
          businessDescription: _description.text,
          businessPhone: _phone.text,
          country: _country.text,
          city: _city.text,
          addressLine: _address.text,
        );
  }

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authControllerProvider);
    return AuthShell(
      eyebrow: 'Seller onboarding',
      title: 'Tell us about your business',
      description: 'Seller profiles are reviewed by NexaMarket before dashboard access is unlocked.',
      child: Form(
        key: _formKey,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            if (auth.message != null) ...[
              MessageBanner(message: auth.message!),
              const SizedBox(height: 16),
            ],
            _field(_businessName, 'Business name'),
            const SizedBox(height: 14),
            TextFormField(
              controller: _description,
              enabled: !auth.busy,
              minLines: 3,
              maxLines: 5,
              textCapitalization: TextCapitalization.sentences,
              decoration: const InputDecoration(
                labelText: 'Business description (optional)',
                alignLabelWithHint: true,
              ),
            ),
            const SizedBox(height: 14),
            _field(_phone, 'Business phone', keyboardType: TextInputType.phone),
            const SizedBox(height: 14),
            _field(_country, 'Country'),
            const SizedBox(height: 14),
            _field(_city, 'City'),
            const SizedBox(height: 14),
            TextFormField(
              controller: _address,
              enabled: !auth.busy,
              textInputAction: TextInputAction.done,
              decoration: const InputDecoration(
                labelText: 'Address (optional)',
              ),
              onFieldSubmitted: (_) {
                if (!auth.busy) _submit();
              },
            ),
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
                  : const Text('Submit seller profile'),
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
    TextInputType? keyboardType,
  }) {
    return TextFormField(
      controller: controller,
      enabled: !ref.watch(authControllerProvider).busy,
      keyboardType: keyboardType,
      textCapitalization: keyboardType == null
          ? TextCapitalization.words
          : TextCapitalization.none,
      textInputAction: TextInputAction.next,
      decoration: InputDecoration(labelText: label),
      validator: (value) => value == null || value.trim().isEmpty
          ? 'Enter ${label.toLowerCase()}'
          : null,
    );
  }
}
