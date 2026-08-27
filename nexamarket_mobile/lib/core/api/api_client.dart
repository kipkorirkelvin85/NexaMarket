import 'package:dio/dio.dart';

import '../storage/secure_storage_service.dart';
import 'api_config.dart';

class ApiClient {
  ApiClient({SecureStorageService? storage})
    : _storage = storage ?? SecureStorageService() {
    final options = BaseOptions(
      baseUrl: ApiConfig.baseUrl,
      connectTimeout: ApiConfig.connectTimeout,
      receiveTimeout: ApiConfig.receiveTimeout,
      headers: const {'Accept': 'application/json'},
      contentType: Headers.jsonContentType,
    );

    dio = Dio(options);
    _sessionDio = Dio(options.copyWith());

    dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          final accessToken = await _storage.getAccessToken();
          final isPublicRequest =
              options.path.endsWith('/auth/login') ||
              options.path.endsWith('/auth/register') ||
              options.path.endsWith('/auth/refresh') ||
              options.path.endsWith('/auth/logout') ||
              options.path.endsWith('/marketplace/settings');

          if (!isPublicRequest &&
              accessToken != null &&
              accessToken.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $accessToken';
          }

          if (options.path.endsWith('/auth/logout')) {
            final cookie = await _storage.getRefreshCookie();
            if (cookie != null && cookie.isNotEmpty) {
              options.headers['Cookie'] = cookie;
            }
          }

          handler.next(options);
        },
        onResponse: (response, handler) async {
          await _captureRefreshCookie(response);
          handler.next(response);
        },
        onError: (error, handler) async {
          if (_canRefresh(error)) {
            try {
              final token = await _refreshAccessToken();
              if (token != null) {
                final request = error.requestOptions;
                request.headers['Authorization'] = 'Bearer $token';
                request.extra[_retriedKey] = true;
                handler.resolve(await dio.fetch<dynamic>(request));
                return;
              }
            } on DioException catch (refreshError) {
              // Preserve the refresh failure. This lets the auth controller
              // distinguish a rejected refresh token from a temporary outage.
              handler.next(refreshError);
              return;
            }
          }
          handler.next(error);
        },
      ),
    );
  }

  final SecureStorageService _storage;
  static const _retriedKey = 'nexamarket_auth_retried';

  late final Dio dio;
  late final Dio _sessionDio;

  Future<Response<dynamic>> refreshSession() async {
    final cookie = await _storage.getRefreshCookie();
    if (cookie == null || cookie.isEmpty) {
      throw DioException(
        requestOptions: RequestOptions(path: '/auth/refresh'),
        type: DioExceptionType.badResponse,
        response: Response<dynamic>(
          requestOptions: RequestOptions(path: '/auth/refresh'),
          statusCode: 401,
          data: const {
            'code': 'INVALID_REFRESH_TOKEN',
            'message': 'The saved session is no longer valid.',
          },
        ),
      );
    }

    final response = await _sessionDio.post<dynamic>(
      '/auth/refresh',
      options: Options(headers: {'Cookie': cookie}),
    );
    await _captureRefreshCookie(response);

    final token = _accessTokenFrom(response);
    if (token != null) {
      await _storage.saveAccessToken(token);
    }
    return response;
  }

  bool _canRefresh(DioException error) {
    final path = error.requestOptions.path;
    return error.response?.statusCode == 401 &&
        error.requestOptions.extra[_retriedKey] != true &&
        !path.contains('/auth/login') &&
        !path.contains('/auth/register') &&
        !path.contains('/auth/refresh') &&
        !path.contains('/auth/logout');
  }

  Future<String?> _refreshAccessToken() async {
    final response = await refreshSession();
    return _accessTokenFrom(response);
  }

  String? _accessTokenFrom(Response<dynamic> response) {
    final data = response.data;
    if (data is! Map) return null;
    final token = data['accessToken']?.toString();
    return token == null || token.isEmpty ? null : token;
  }

  Future<void> _captureRefreshCookie(Response<dynamic> response) async {
    final values = response.headers['set-cookie'];
    if (values == null) return;

    for (final value in values) {
      final pair = value.split(';').first.trim();
      if (pair.isNotEmpty && !pair.endsWith('=')) {
        await _storage.saveRefreshCookie(pair);
        return;
      }
    }
  }
}
