import 'package:flutter_test/flutter_test.dart';
import 'package:nexamarket_mobile/app/router.dart';
import 'package:nexamarket_mobile/features/auth/data/models/auth_models.dart';

void main() {
  SessionRoute route(String recommended, List<String> roles) {
    return SessionRoute(
      roles: roles,
      recommendedRoute: recommended,
      roleRoutes: const {},
    );
  }

  test('maps backend consumer session routes to mobile destinations', () {
    expect(
      mobileRouteForSession(route('/marketplace', ['BUYER']), null),
      '/buyer',
    );
    expect(
      mobileRouteForSession(route('/seller/onboarding', ['SELLER']), null),
      '/seller/onboarding',
    );
    expect(
      mobileRouteForSession(
        route('/seller/pending-verification', ['SELLER']),
        null,
      ),
      '/seller/pending-verification',
    );
    expect(
      mobileRouteForSession(route('/agent/dashboard', ['AGENT']), null),
      '/agent',
    );
  });

  test('keeps administrators and unknown roles out of consumer routes', () {
    expect(
      mobileRouteForSession(route('/admin/dashboard', ['ADMIN']), null),
      '/unsupported-role',
    );
    expect(
      mobileRouteForSession(route('/', ['UNKNOWN']), null),
      '/unsupported-role',
    );
  });
}
