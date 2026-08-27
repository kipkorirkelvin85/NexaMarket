import '../../features/auth/data/models/auth_models.dart';

String resolveMobileSessionRoute(SessionRoute? route, List<String>? userRoles) {
  final roles = route?.roles ?? userRoles ?? const <String>[];
  if (roles.contains('ADMIN')) return '/unsupported-role';
  return switch (route?.recommendedRoute) {
    '/seller/onboarding' => '/seller/onboarding',
    '/seller/pending-verification' => '/seller/pending-verification',
    '/seller/verification-rejected' => '/seller/verification-rejected',
    '/seller/dashboard' => '/seller',
    '/agent/onboarding' => '/agent/onboarding',
    '/agent/pending-verification' => '/agent/pending-verification',
    '/agent/verification-rejected' => '/agent/verification-rejected',
    '/agent/dashboard' => '/agent',
    '/marketplace' ||
    '/buyer/onboarding' when roles.contains('BUYER') => '/buyer',
    _ => '/unsupported-role',
  };
}
