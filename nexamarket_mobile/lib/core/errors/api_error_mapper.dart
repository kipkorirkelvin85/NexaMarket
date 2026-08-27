import 'package:dio/dio.dart';

abstract final class ApiErrorMapper {
  static String message(
    DioException error, {
    String fallback = 'The request could not be completed.',
  }) {
    final data = error.response?.data;

    if (data is Map) {
      final details = data['details'];
      if (details is Map && details.isNotEmpty) {
        final first = details.entries.first;
        final field = _friendlyField(first.key.toString());
        final detail = first.value.toString().trim();
        if (detail.isNotEmpty) {
          return '$field $detail';
        }
      }

      final backendMessage = data['message']?.toString().trim();
      if (backendMessage != null && backendMessage.isNotEmpty) {
        return backendMessage;
      }
    }

    if (isConnectionFailure(error)) {
      return 'Unable to connect to NexaMarket. Check your connection and try again.';
    }

    return switch (error.response?.statusCode) {
      400 => 'Please check the information you entered.',
      401 => 'Your session is no longer valid. Please sign in again.',
      403 => 'Your account cannot perform this action.',
      409 => 'That information conflicts with an existing account.',
      final status when status != null && status >= 500 =>
        'NexaMarket is temporarily unavailable. Please try again shortly.',
      _ => fallback,
    };
  }

  static bool isConnectionFailure(DioException error) {
    return error.type == DioExceptionType.connectionTimeout ||
        error.type == DioExceptionType.sendTimeout ||
        error.type == DioExceptionType.receiveTimeout ||
        error.type == DioExceptionType.connectionError;
  }

  static bool isInvalidSession(DioException error) {
    return error.response?.statusCode == 401;
  }

  static String _friendlyField(String field) {
    if (field.isEmpty) return 'Field';
    final spaced = field.replaceAllMapped(
      RegExp(r'([a-z])([A-Z])'),
      (match) => '${match.group(1)} ${match.group(2)}',
    );
    return '${spaced[0].toUpperCase()}${spaced.substring(1)}';
  }
}
