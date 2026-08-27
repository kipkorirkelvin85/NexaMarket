class LoginRequest {
  const LoginRequest({required this.email, required this.password});

  final String email;
  final String password;

  Map<String, dynamic> toJson() {
    return {'email': email, 'password': password};
  }
}

class RegisterRequest {
  const RegisterRequest({
    required this.email,
    required this.password,
    required this.firstName,
    required this.lastName,
    required this.role,
    this.phoneNumber,
  });

  final String email;
  final String password;
  final String firstName;
  final String lastName;
  final String role;
  final String? phoneNumber;

  Map<String, dynamic> toJson() {
    return {
      'email': email,
      'password': password,
      'firstName': firstName,
      'lastName': lastName,
      'role': role,
      if (phoneNumber != null && phoneNumber!.trim().isNotEmpty)
        'phoneNumber': phoneNumber,
    };
  }
}

class AuthUser {
  const AuthUser({
    required this.id,
    required this.email,
    required this.firstName,
    required this.lastName,
    required this.roles,
    this.status = 'ACTIVE',
    this.phoneNumber,
    this.emailVerified = false,
    this.phoneVerified = false,
  });

  final dynamic id;
  final String email;
  final String firstName;
  final String lastName;
  final String? phoneNumber;
  final List<String> roles;
  final String status;
  final bool emailVerified;
  final bool phoneVerified;

  factory AuthUser.fromJson(Map<String, dynamic> json) {
    final rawRoles = json['roles'];

    return AuthUser(
      id: json['id'],
      email: json['email']?.toString() ?? '',
      firstName: json['firstName']?.toString() ?? '',
      lastName: json['lastName']?.toString() ?? '',
      phoneNumber: json['phoneNumber']?.toString(),
      roles: rawRoles is List
          ? rawRoles.map((role) => role.toString()).toList()
          : const [],
      status: json['status']?.toString() ?? 'ACTIVE',
      emailVerified: json['emailVerified'] == true,
      phoneVerified: json['phoneVerified'] == true,
    );
  }

  String get fullName => '$firstName $lastName'.trim();
}

class SessionRoute {
  const SessionRoute({
    required this.roles,
    required this.recommendedRoute,
    required this.roleRoutes,
  });

  final List<String> roles;
  final String recommendedRoute;
  final Map<String, String> roleRoutes;

  factory SessionRoute.fromJson(Map<String, dynamic> json) {
    final rawRoles = json['roles'];
    final rawRoleRoutes = json['roleRoutes'];

    return SessionRoute(
      roles: rawRoles is List
          ? rawRoles.map((role) => role.toString()).toList()
          : const [],
      recommendedRoute: json['recommendedRoute']?.toString() ?? '/',
      roleRoutes: rawRoleRoutes is Map
          ? rawRoleRoutes.map(
              (key, value) => MapEntry(key.toString(), value.toString()),
            )
          : const {},
    );
  }
}

class MarketplaceSettings {
  const MarketplaceSettings({
    required this.maintenanceMode,
    required this.sellerRegistrationEnabled,
    required this.agentRegistrationEnabled,
  });

  final bool maintenanceMode;
  final bool sellerRegistrationEnabled;
  final bool agentRegistrationEnabled;

  factory MarketplaceSettings.fromJson(Map<String, dynamic> json) {
    return MarketplaceSettings(
      maintenanceMode: json['maintenanceMode'] == true,
      sellerRegistrationEnabled: json['sellerRegistrationEnabled'] == true,
      agentRegistrationEnabled: json['agentRegistrationEnabled'] == true,
    );
  }
}

class AuthResponse {
  const AuthResponse({required this.accessToken, required this.user});

  final String accessToken;
  final AuthUser user;

  factory AuthResponse.fromJson(Map<String, dynamic> json) {
    return AuthResponse(
      accessToken: json['accessToken']?.toString() ?? '',
      user: AuthUser.fromJson(Map<String, dynamic>.from(json['user'] as Map)),
    );
  }
}
