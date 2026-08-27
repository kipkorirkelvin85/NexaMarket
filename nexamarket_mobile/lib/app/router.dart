import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/auth/auth_controller.dart';
import '../core/auth/auth_state.dart';
import '../core/auth/session_route_resolver.dart';
import '../core/widgets/nexa_logo.dart';
import '../features/agent/agent_dashboard_page.dart';
import '../features/agent/agent_onboarding_page.dart';
import '../features/auth/data/models/auth_models.dart';
import '../features/auth/presentation/login_page.dart';
import '../features/auth/presentation/register_page.dart';
import '../features/auth/presentation/session_unavailable_page.dart';
import '../features/auth/presentation/unsupported_role_page.dart';
import '../features/auth/presentation/verification_state_page.dart';
import '../features/buyer/buyer_home_page.dart';
import '../features/marketplace/marketplace_page.dart';
import '../features/marketplace/presentation/catalogue_page.dart';
import '../features/marketplace/presentation/product_detail_page.dart';
import '../features/seller/seller_dashboard_page.dart';
import '../features/seller/seller_onboarding_page.dart';

class AuthRefreshNotifier extends ChangeNotifier {
  AuthRefreshNotifier(this.ref) {
    ref.listen<AuthState>(authControllerProvider, (_, _) => notifyListeners());
  }

  final Ref ref;
}

final routerProvider = Provider<GoRouter>((ref) {
  final refreshNotifier = AuthRefreshNotifier(ref);
  ref.onDispose(refreshNotifier.dispose);

  return GoRouter(
    initialLocation: '/',
    refreshListenable: refreshNotifier,
    redirect: (context, state) {
      final auth = ref.read(authControllerProvider);
      final location = state.matchedLocation;
      final isPublicMarketplace =
          location == '/marketplace' ||
          location == '/search' ||
          location.startsWith('/products/') ||
          location.startsWith('/categories/');
      final isPublic =
          location == '/' ||
          location == '/login' ||
          location == '/register' ||
          isPublicMarketplace;

      if (auth.status == AuthStatus.initial ||
          auth.status == AuthStatus.restoring) {
        return location == '/loading' ? null : '/loading';
      }

      if (auth.status == AuthStatus.sessionUnavailable) {
        return location == '/session-unavailable'
            ? null
            : '/session-unavailable';
      }

      if (auth.status == AuthStatus.unauthenticated) {
        return isPublic ? null : '/';
      }

      if (auth.status == AuthStatus.authenticated) {
        if (isPublicMarketplace) return null;
        final expected = mobileRouteForSession(auth.route, auth.user?.roles);
        return location == expected ? null : expected;
      }

      return null;
    },
    routes: [
      GoRoute(path: '/', builder: (_, _) => const MarketplacePage()),
      GoRoute(path: '/marketplace', builder: (_, _) => const CataloguePage()),
      GoRoute(
        path: '/search',
        builder: (_, state) =>
            CataloguePage(initialQuery: state.uri.queryParameters['q']),
      ),
      GoRoute(
        path: '/categories/:slug',
        builder: (_, state) =>
            CataloguePage(categorySlug: state.pathParameters['slug']),
      ),
      GoRoute(
        path: '/products/:slug',
        builder: (_, state) =>
            ProductDetailPage(slug: state.pathParameters['slug']!),
      ),
      GoRoute(path: '/loading', builder: (_, _) => const _LoadingPage()),
      GoRoute(path: '/login', builder: (_, _) => const LoginPage()),
      GoRoute(
        path: '/register',
        builder: (_, state) => RegisterPage(
          initialRole:
              state.uri.queryParameters['role']?.toUpperCase() ?? 'BUYER',
        ),
      ),
      GoRoute(path: '/buyer', builder: (_, _) => const BuyerHomePage()),
      GoRoute(
        path: '/seller/onboarding',
        builder: (_, _) => const SellerOnboardingPage(),
      ),
      GoRoute(
        path: '/seller/pending-verification',
        builder: (_, _) =>
            const VerificationStatePage(role: 'SELLER', rejected: false),
      ),
      GoRoute(
        path: '/seller/verification-rejected',
        builder: (_, _) =>
            const VerificationStatePage(role: 'SELLER', rejected: true),
      ),
      GoRoute(path: '/seller', builder: (_, _) => const SellerDashboardPage()),
      GoRoute(
        path: '/agent/onboarding',
        builder: (_, _) => const AgentOnboardingPage(),
      ),
      GoRoute(
        path: '/agent/pending-verification',
        builder: (_, _) =>
            const VerificationStatePage(role: 'AGENT', rejected: false),
      ),
      GoRoute(
        path: '/agent/verification-rejected',
        builder: (_, _) =>
            const VerificationStatePage(role: 'AGENT', rejected: true),
      ),
      GoRoute(path: '/agent', builder: (_, _) => const AgentDashboardPage()),
      GoRoute(
        path: '/unsupported-role',
        builder: (_, _) => const UnsupportedRolePage(),
      ),
      GoRoute(
        path: '/session-unavailable',
        builder: (_, _) => const SessionUnavailablePage(),
      ),
    ],
  );
});

String mobileRouteForSession(SessionRoute? route, List<String>? userRoles) {
  return resolveMobileSessionRoute(route, userRoles);
}

class _LoadingPage extends StatelessWidget {
  const _LoadingPage();

  @override
  Widget build(BuildContext context) {
    return const Scaffold(
      body: SafeArea(
        child: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              NexaLogo(),
              SizedBox(height: 28),
              CircularProgressIndicator(),
              SizedBox(height: 14),
              Text('Loading your NexaMarket experience…'),
            ],
          ),
        ),
      ),
    );
  }
}
