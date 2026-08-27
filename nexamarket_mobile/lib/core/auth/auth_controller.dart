import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../features/auth/data/models/auth_models.dart';
import '../../features/auth/data/repositories/auth_repository.dart';
import '../errors/api_error_mapper.dart';
import 'auth_state.dart';

final authRepositoryProvider = Provider<AuthRepository>((ref) {
  return AuthRepository();
});

final authControllerProvider = NotifierProvider<AuthController, AuthState>(
  AuthController.new,
);

class AuthController extends Notifier<AuthState> {
  late final AuthRepository _repository;

  @override
  AuthState build() {
    _repository = ref.read(authRepositoryProvider);
    Future.microtask(restoreSession);
    return const AuthState.initial();
  }

  Future<void> restoreSession() async {
    state = state.copyWith(
      status: AuthStatus.restoring,
      busy: false,
      clearMessage: true,
    );

    final token = await _repository.getAccessToken();
    final refreshCookie = await _repository.getRefreshCookie();

    if ((token == null || token.isEmpty) &&
        (refreshCookie == null || refreshCookie.isEmpty)) {
      state = const AuthState(status: AuthStatus.unauthenticated);
      return;
    }

    try {
      final AuthUser user;
      if (token == null || token.isEmpty) {
        user = (await _repository.refreshSession()).user;
      } else {
        user = await _repository.getCurrentUser();
      }
      final route = await _repository.getSessionRoute();
      state = AuthState(
        status: AuthStatus.authenticated,
        user: user,
        route: route,
      );
    } on DioException catch (error) {
      if (ApiErrorMapper.isInvalidSession(error)) {
        await _repository.clearSession();
        state = AuthState(
          status: AuthStatus.unauthenticated,
          message: ApiErrorMapper.message(error),
        );
      } else {
        state = AuthState(
          status: AuthStatus.sessionUnavailable,
          message: ApiErrorMapper.message(
            error,
            fallback: 'Unable to verify your saved session right now.',
          ),
        );
      }
    } catch (_) {
      state = const AuthState(
        status: AuthStatus.sessionUnavailable,
        message: 'Unable to verify your saved session right now.',
      );
    }
  }

  Future<bool> login({required String email, required String password}) async {
    if (state.busy) return false;
    state = state.copyWith(busy: true, clearMessage: true);

    try {
      final response = await _repository.login(
        email: email,
        password: password,
      );
      return await _completeAuthentication(response.user);
    } on DioException catch (error) {
      state = AuthState(
        status: AuthStatus.unauthenticated,
        message: ApiErrorMapper.message(error, fallback: 'Unable to sign in.'),
      );
      return false;
    } catch (_) {
      state = const AuthState(
        status: AuthStatus.unauthenticated,
        message: 'Unable to sign in.',
      );
      return false;
    }
  }

  Future<bool> register({
    required String email,
    required String password,
    required String firstName,
    required String lastName,
    required String role,
    String? phoneNumber,
  }) async {
    if (state.busy) return false;
    state = state.copyWith(busy: true, clearMessage: true);

    try {
      final response = await _repository.register(
        email: email,
        password: password,
        firstName: firstName,
        lastName: lastName,
        role: role,
        phoneNumber: phoneNumber,
      );
      return await _completeAuthentication(response.user);
    } on DioException catch (error) {
      state = AuthState(
        status: AuthStatus.unauthenticated,
        message: ApiErrorMapper.message(
          error,
          fallback: 'Unable to create your account.',
        ),
      );
      return false;
    } catch (_) {
      state = const AuthState(
        status: AuthStatus.unauthenticated,
        message: 'Unable to create your account.',
      );
      return false;
    }
  }

  Future<bool> _completeAuthentication(AuthUser user) async {
    try {
      final route = await _repository.getSessionRoute();
      state = AuthState(
        status: AuthStatus.authenticated,
        user: user,
        route: route,
      );
      return true;
    } on DioException catch (error) {
      state = AuthState(
        status: AuthStatus.sessionUnavailable,
        user: user,
        message: ApiErrorMapper.message(
          error,
          fallback: 'Signed in, but your workspace could not be loaded.',
        ),
      );
      return false;
    }
  }

  Future<void> refreshSessionRoute() async {
    if (state.busy) return;
    state = state.copyWith(busy: true, clearMessage: true);
    try {
      final user = await _repository.getCurrentUser();
      final route = await _repository.getSessionRoute();
      state = AuthState(
        status: AuthStatus.authenticated,
        user: user,
        route: route,
      );
    } on DioException catch (error) {
      if (ApiErrorMapper.isInvalidSession(error)) {
        await _repository.clearSession();
        state = AuthState(
          status: AuthStatus.unauthenticated,
          message: ApiErrorMapper.message(error),
        );
      } else {
        state = state.copyWith(
          status: AuthStatus.sessionUnavailable,
          busy: false,
          message: ApiErrorMapper.message(error),
        );
      }
    }
  }

  Future<bool> onboardSeller({
    required String businessName,
    required String businessDescription,
    required String businessPhone,
    required String country,
    required String city,
    required String addressLine,
  }) async {
    return _submitOnboarding(
      () => _repository.onboardSeller(
        businessName: businessName,
        businessDescription: businessDescription,
        businessPhone: businessPhone,
        country: country,
        city: city,
        addressLine: addressLine,
      ),
    );
  }

  Future<bool> onboardAgent({
    required String displayName,
    required String phoneNumber,
    required String city,
  }) async {
    return _submitOnboarding(
      () => _repository.onboardAgent(
        displayName: displayName,
        phoneNumber: phoneNumber,
        city: city,
      ),
    );
  }

  Future<bool> _submitOnboarding(Future<void> Function() submit) async {
    if (state.busy) return false;
    state = state.copyWith(busy: true, clearMessage: true);
    try {
      await submit();
      final route = await _repository.getSessionRoute();
      state = state.copyWith(
        status: AuthStatus.authenticated,
        route: route,
        busy: false,
        clearMessage: true,
      );
      return true;
    } on DioException catch (error) {
      state = state.copyWith(
        busy: false,
        message: ApiErrorMapper.message(error),
      );
      return false;
    }
  }

  Future<void> logout() async {
    if (state.busy) return;
    state = state.copyWith(busy: true, clearMessage: true);
    await _repository.logout();
    state = const AuthState(status: AuthStatus.unauthenticated);
  }
}
