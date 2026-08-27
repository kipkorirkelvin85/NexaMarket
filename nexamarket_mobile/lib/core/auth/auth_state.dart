import '../../features/auth/data/models/auth_models.dart';

enum AuthStatus {
  initial,
  restoring,
  authenticated,
  unauthenticated,
  sessionUnavailable,
}

class AuthState {
  const AuthState({
    required this.status,
    this.user,
    this.route,
    this.message,
    this.busy = false,
  });

  const AuthState.initial()
    : status = AuthStatus.initial,
      user = null,
      route = null,
      message = null,
      busy = false;

  final AuthStatus status;
  final AuthUser? user;
  final SessionRoute? route;
  final String? message;
  final bool busy;

  AuthState copyWith({
    AuthStatus? status,
    AuthUser? user,
    SessionRoute? route,
    String? message,
    bool? busy,
    bool clearUser = false,
    bool clearRoute = false,
    bool clearMessage = false,
  }) {
    return AuthState(
      status: status ?? this.status,
      user: clearUser ? null : (user ?? this.user),
      route: clearRoute ? null : (route ?? this.route),
      message: clearMessage ? null : (message ?? this.message),
      busy: busy ?? this.busy,
    );
  }
}
