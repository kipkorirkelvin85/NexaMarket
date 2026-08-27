import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../app/theme/app_colors.dart';
import '../../../core/auth/auth_controller.dart';
import '../../../core/widgets/message_banner.dart';
import '../data/models/auth_models.dart';
import 'widgets/auth_shell.dart';

class RegisterPage extends ConsumerStatefulWidget {
  const RegisterPage({super.key, this.initialRole = 'BUYER'});

  final String initialRole;

  @override
  ConsumerState<RegisterPage> createState() => _RegisterPageState();
}

class _RegisterPageState extends ConsumerState<RegisterPage> {
  final _formKey = GlobalKey<FormState>();
  final _firstNameController = TextEditingController();
  final _lastNameController = TextEditingController();
  final _emailController = TextEditingController();
  final _phoneController = TextEditingController();
  final _passwordController = TextEditingController();

  late String _role;
  late Future<MarketplaceSettings> _settingsFuture;
  bool _obscurePassword = true;

  static const _roles = <_RoleOption>[
    _RoleOption(
      value: 'BUYER',
      label: 'Buyer',
      description: 'Shop across NexaMarket.',
      icon: Icons.shopping_bag_outlined,
    ),
    _RoleOption(
      value: 'SELLER',
      label: 'Seller',
      description: 'List products and grow reach.',
      icon: Icons.storefront_outlined,
    ),
    _RoleOption(
      value: 'AGENT',
      label: 'Agent',
      description: 'Promote and earn commission.',
      icon: Icons.paid_outlined,
    ),
  ];

  @override
  void initState() {
    super.initState();
    _role = {'BUYER', 'SELLER', 'AGENT'}.contains(widget.initialRole)
        ? widget.initialRole
        : 'BUYER';
    _loadSettings();
  }

  void _loadSettings() {
    _settingsFuture = ref.read(authRepositoryProvider).getMarketplaceSettings();
  }

  @override
  void dispose() {
    _firstNameController.dispose();
    _lastNameController.dispose();
    _emailController.dispose();
    _phoneController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  bool _roleUnavailable(String role, MarketplaceSettings settings) {
    if (settings.maintenanceMode) return true;
    if (role == 'SELLER') return !settings.sellerRegistrationEnabled;
    if (role == 'AGENT') return !settings.agentRegistrationEnabled;
    return false;
  }

  Future<void> _register(MarketplaceSettings settings) async {
    if (settings.maintenanceMode || _roleUnavailable(_role, settings)) return;
    if (!_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();

    await ref
        .read(authControllerProvider.notifier)
        .register(
          firstName: _firstNameController.text,
          lastName: _lastNameController.text,
          email: _emailController.text,
          phoneNumber: _phoneController.text,
          password: _passwordController.text,
          role: _role,
        );
  }

  @override
  Widget build(BuildContext context) {
    final authState = ref.watch(authControllerProvider);

    return AuthShell(
      eyebrow: 'Create account',
      title: 'Choose how you want to use NexaMarket',
      description: 'You can join as a buyer, seller or agent. Seller and agent accounts complete onboarding before dashboard access.',
      child: FutureBuilder<MarketplaceSettings>(
        future: _settingsFuture,
        builder: (context, snapshot) {
          final settings = snapshot.data;
          final settingsLoading =
              snapshot.connectionState == ConnectionState.waiting;
          final settingsError = snapshot.hasError;
          final loading = authState.busy;
          final selectedOption = _roles.firstWhere(
            (option) => option.value == _role,
          );
          final canSubmit =
              settings != null &&
              !settings.maintenanceMode &&
              !_roleUnavailable(_role, settings) &&
              !loading;

          return Form(
            key: _formKey,
            child: AutofillGroup(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  if (settingsLoading) ...[
                    const LinearProgressIndicator(),
                    const SizedBox(height: 10),
                    const Text(
                      'Checking registration availability…',
                      textAlign: TextAlign.center,
                    ),
                    const SizedBox(height: 18),
                  ],
                  if (settingsError) ...[
                    MessageBanner(
                      message: snapshot.error is Exception
                          ? 'Registration availability could not be confirmed. Check your connection and retry.'
                          : 'Registration availability could not be confirmed.',
                      action: IconButton(
                        tooltip: 'Retry',
                        onPressed: () => setState(_loadSettings),
                        icon: const Icon(Icons.refresh_rounded),
                      ),
                    ),
                    const SizedBox(height: 18),
                  ],
                  if (settings?.maintenanceMode == true) ...[
                    const MessageBanner(
                      message: 'NexaMarket is temporarily in maintenance mode. Registration is unavailable right now.',
                      icon: Icons.engineering_outlined,
                      backgroundColor: AppColors.softAmber,
                      foregroundColor: AppColors.textBody,
                      borderColor: Color(0xFFFDE68A),
                    ),
                    const SizedBox(height: 18),
                  ],
                  LayoutBuilder(
                    builder: (context, constraints) {
                      final width = (constraints.maxWidth - 16) / 3;
                      return Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          for (
                            var index = 0;
                            index < _roles.length;
                            index++
                          ) ...[
                            if (index > 0) const SizedBox(width: 8),
                            SizedBox(
                              width: width,
                              child: _RoleCard(
                                option: _roles[index],
                                selected: _role == _roles[index].value,
                                unavailable:
                                    settings == null ||
                                    _roleUnavailable(
                                      _roles[index].value,
                                      settings,
                                    ),
                                onTap: () =>
                                    setState(() => _role = _roles[index].value),
                              ),
                            ),
                          ],
                        ],
                      );
                    },
                  ),
                  const SizedBox(height: 22),
                  if (authState.message != null) ...[
                    MessageBanner(message: authState.message!),
                    const SizedBox(height: 18),
                  ],
                  Row(
                    children: [
                      Expanded(
                        child: TextFormField(
                          controller: _firstNameController,
                          enabled: !loading,
                          autofillHints: const [AutofillHints.givenName],
                          textCapitalization: TextCapitalization.words,
                          textInputAction: TextInputAction.next,
                          decoration: const InputDecoration(
                            labelText: 'First name',
                          ),
                          validator: _required('Enter your first name'),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: TextFormField(
                          controller: _lastNameController,
                          enabled: !loading,
                          autofillHints: const [AutofillHints.familyName],
                          textCapitalization: TextCapitalization.words,
                          textInputAction: TextInputAction.next,
                          decoration: const InputDecoration(
                            labelText: 'Last name',
                          ),
                          validator: _required('Enter your last name'),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  TextFormField(
                    controller: _emailController,
                    enabled: !loading,
                    autofillHints: const [AutofillHints.email],
                    keyboardType: TextInputType.emailAddress,
                    textCapitalization: TextCapitalization.none,
                    textInputAction: TextInputAction.next,
                    decoration: const InputDecoration(
                      labelText: 'Email address',
                      hintText: 'you@example.com',
                    ),
                    validator: (value) {
                      final email = value?.trim() ?? '';
                      if (email.isEmpty) return 'Enter your email address';
                      if (!RegExp(r'^\S+@\S+\.\S+$').hasMatch(email)) {
                        return 'Enter a valid email address';
                      }
                      return null;
                    },
                  ),
                  const SizedBox(height: 16),
                  TextFormField(
                    controller: _phoneController,
                    enabled: !loading,
                    autofillHints: const [AutofillHints.telephoneNumber],
                    keyboardType: TextInputType.phone,
                    textInputAction: TextInputAction.next,
                    decoration: const InputDecoration(
                      labelText: 'Phone number (optional)',
                      hintText: '+2547…',
                    ),
                    validator: (value) {
                      final phone = value?.trim() ?? '';
                      if (phone.isNotEmpty &&
                          !RegExp(r'^\+?[0-9]{7,15}$').hasMatch(phone)) {
                        return 'Enter 7–15 digits, with an optional +';
                      }
                      return null;
                    },
                  ),
                  const SizedBox(height: 16),
                  TextFormField(
                    controller: _passwordController,
                    enabled: !loading,
                    autofillHints: const [AutofillHints.newPassword],
                    obscureText: _obscurePassword,
                    textInputAction: TextInputAction.done,
                    onFieldSubmitted: (_) {
                      if (canSubmit) _register(settings);
                    },
                    decoration: InputDecoration(
                      labelText: 'Password',
                      helperText: 'At least 8 characters.',
                      suffixIcon: IconButton(
                        tooltip: _obscurePassword
                            ? 'Show password'
                            : 'Hide password',
                        onPressed: loading
                            ? null
                            : () => setState(
                                () => _obscurePassword = !_obscurePassword,
                              ),
                        icon: Icon(
                          _obscurePassword
                              ? Icons.visibility_outlined
                              : Icons.visibility_off_outlined,
                        ),
                      ),
                    ),
                    validator: (value) {
                      if (value == null || value.isEmpty) {
                        return 'Enter a password';
                      }
                      if (value.length < 8) {
                        return 'Password must contain at least 8 characters';
                      }
                      if (value.length > 72) {
                        return 'Password must contain no more than 72 characters';
                      }
                      return null;
                    },
                  ),
                  const SizedBox(height: 22),
                  FilledButton(
                    onPressed: canSubmit ? () => _register(settings) : null,
                    child: loading
                        ? const SizedBox(
                            width: 21,
                            height: 21,
                            child: CircularProgressIndicator(
                              strokeWidth: 2,
                              color: Colors.white,
                            ),
                          )
                        : Text('Continue as ${selectedOption.label}'),
                  ),
                  const SizedBox(height: 14),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Text('Already registered?'),
                      TextButton(
                        onPressed: loading ? null : () => context.go('/login'),
                        child: const Text('Sign in'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }

  String? Function(String?) _required(String message) {
    return (value) => value == null || value.trim().isEmpty ? message : null;
  }
}

class _RoleOption {
  const _RoleOption({
    required this.value,
    required this.label,
    required this.description,
    required this.icon,
  });

  final String value;
  final String label;
  final String description;
  final IconData icon;
}

class _RoleCard extends StatelessWidget {
  const _RoleCard({
    required this.option,
    required this.selected,
    required this.unavailable,
    required this.onTap,
  });

  final _RoleOption option;
  final bool selected;
  final bool unavailable;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      selected: selected,
      enabled: !unavailable,
      label: unavailable
          ? '${option.label}. Temporarily unavailable.'
          : '${option.label}. ${option.description}',
      child: InkWell(
        onTap: unavailable ? null : onTap,
        borderRadius: BorderRadius.circular(16),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 160),
          constraints: const BoxConstraints(minHeight: 142),
          padding: const EdgeInsets.all(12),
          decoration: BoxDecoration(
            color: selected ? AppColors.softGreen : AppColors.surface,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: selected ? AppColors.primary : AppColors.border,
              width: selected ? 1.5 : 1,
            ),
          ),
          child: Opacity(
            opacity: unavailable ? 0.48 : 1,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Icon(
                  option.icon,
                  color: selected ? AppColors.primary : AppColors.textMuted,
                ),
                const SizedBox(height: 12),
                Text(
                  option.label,
                  style: const TextStyle(
                    color: AppColors.navy,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  unavailable ? 'Temporarily unavailable.' : option.description,
                  style: const TextStyle(
                    color: AppColors.textMuted,
                    fontSize: 11,
                    height: 1.35,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
