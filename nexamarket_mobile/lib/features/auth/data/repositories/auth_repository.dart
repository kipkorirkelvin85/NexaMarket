import 'package:dio/dio.dart';

import '../../../../core/api/api_client.dart';
import '../../../../core/storage/secure_storage_service.dart';
import '../models/auth_models.dart';

class AuthRepository {
  AuthRepository({ApiClient? apiClient, SecureStorageService? storage})
    : _apiClient = apiClient ?? ApiClient(),
      _storage = storage ?? SecureStorageService();

  final ApiClient _apiClient;
  final SecureStorageService _storage;

  Future<AuthResponse> login({
    required String email,
    required String password,
  }) async {
    final request = LoginRequest(email: email.trim(), password: password);

    final response = await _apiClient.dio.post(
      '/auth/login',
      data: request.toJson(),
    );

    final authResponse = AuthResponse.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );

    if (authResponse.accessToken.isEmpty) {
      throw Exception('The server did not return an access token.');
    }

    await _storage.saveAccessToken(authResponse.accessToken);

    return authResponse;
  }

  Future<AuthResponse> register({
    required String email,
    required String password,
    required String firstName,
    required String lastName,
    required String role,
    String? phoneNumber,
  }) async {
    final request = RegisterRequest(
      email: email.trim(),
      password: password,
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      role: role,
      phoneNumber: phoneNumber?.trim(),
    );

    final response = await _apiClient.dio.post(
      '/auth/register',
      data: request.toJson(),
    );

    final authResponse = AuthResponse.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );

    if (authResponse.accessToken.isNotEmpty) {
      await _storage.saveAccessToken(authResponse.accessToken);
    }

    return authResponse;
  }

  Future<AuthUser> getCurrentUser() async {
    final response = await _apiClient.dio.get('/auth/me');

    return AuthUser.fromJson(Map<String, dynamic>.from(response.data as Map));
  }

  Future<AuthResponse> refreshSession() async {
    final response = await _apiClient.refreshSession();
    return AuthResponse.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  Future<SessionRoute> getSessionRoute() async {
    final response = await _apiClient.dio.get('/session/route');
    return SessionRoute.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  Future<MarketplaceSettings> getMarketplaceSettings() async {
    final response = await _apiClient.dio.get('/marketplace/settings');
    return MarketplaceSettings.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  Future<void> onboardSeller({
    required String businessName,
    required String businessDescription,
    required String businessPhone,
    required String country,
    required String city,
    required String addressLine,
  }) async {
    await _apiClient.dio.post(
      '/onboarding/seller',
      data: {
        'businessName': businessName.trim(),
        'businessDescription': businessDescription.trim(),
        'businessPhone': businessPhone.trim(),
        'country': country.trim(),
        'city': city.trim(),
        'addressLine': addressLine.trim(),
      },
    );
  }

  Future<void> onboardAgent({
    required String displayName,
    required String phoneNumber,
    required String city,
  }) async {
    await _apiClient.dio.post(
      '/onboarding/agent',
      data: {
        'displayName': displayName.trim(),
        'phoneNumber': phoneNumber.trim(),
        'city': city.trim(),
      },
    );
  }

  Future<void> logout() async {
    try {
      await _apiClient.dio.post('/auth/logout');
    } on DioException {
      // Local logout must still succeed if the backend is unreachable.
    } finally {
      await _storage.clearSession();
    }
  }

  Future<void> clearSession() {
    return _storage.clearSession();
  }

  Future<String?> getAccessToken() {
    return _storage.getAccessToken();
  }

  Future<String?> getRefreshCookie() {
    return _storage.getRefreshCookie();
  }
}
