import 'api_config.dart';

abstract final class MediaUrlResolver {
  static String? resolve(
    String? value, {
    String apiBaseUrl = ApiConfig.baseUrl,
  }) {
    final raw = value?.trim();
    if (raw == null || raw.isEmpty) return null;

    final apiBase = Uri.tryParse(apiBaseUrl);
    if (apiBase == null || !apiBase.hasScheme || apiBase.host.isEmpty) {
      return null;
    }

    final parsed = Uri.tryParse(raw);
    if (parsed != null && parsed.hasScheme) {
      if (parsed.scheme != 'http' && parsed.scheme != 'https') return null;
      if (!_isLoopback(parsed.host)) return parsed.toString();
      if (!parsed.path.startsWith('/api/v1/')) return null;
      return _apiOrigin(apiBase)
          .replace(
            path: parsed.path,
            query: parsed.hasQuery ? parsed.query : null,
            fragment: parsed.hasFragment ? parsed.fragment : null,
          )
          .toString();
    }

    if (raw.startsWith('/api/v1/')) {
      return _apiOrigin(apiBase).resolve(raw).toString();
    }

    final basePath = apiBase.path.endsWith('/')
        ? apiBase.path
        : '${apiBase.path}/';
    final relative = raw.startsWith('/') ? raw.substring(1) : raw;
    return apiBase
        .replace(path: basePath, query: null, fragment: null)
        .resolve(relative)
        .toString();
  }

  static Uri _apiOrigin(Uri uri) =>
      uri.replace(path: '/', query: null, fragment: null);

  static bool _isLoopback(String host) {
    final normalized = host.toLowerCase();
    return normalized == 'localhost' ||
        normalized == '127.0.0.1' ||
        normalized == '::1';
  }
}
