import 'package:flutter_test/flutter_test.dart';
import 'package:nexamarket_mobile/core/api/media_url_resolver.dart';

void main() {
  const api = 'http://192.168.86.37:8080/api/v1';

  test('keeps reachable absolute image URLs', () {
    expect(
      MediaUrlResolver.resolve(
        'https://cdn.example.com/item.jpg',
        apiBaseUrl: api,
      ),
      'https://cdn.example.com/item.jpg',
    );
  });

  test('resolves API media paths against the configured host', () {
    expect(
      MediaUrlResolver.resolve(
        '/api/v1/media/product-images/7',
        apiBaseUrl: api,
      ),
      'http://192.168.86.37:8080/api/v1/media/product-images/7',
    );
  });

  test('normalizes legacy localhost API media URLs only', () {
    expect(
      MediaUrlResolver.resolve(
        'http://localhost:8080/api/v1/media/product-images/7',
        apiBaseUrl: api,
      ),
      'http://192.168.86.37:8080/api/v1/media/product-images/7',
    );
    expect(
      MediaUrlResolver.resolve(
        'http://localhost:3000/image.jpg',
        apiBaseUrl: api,
      ),
      isNull,
    );
  });

  test('returns null for empty and unsupported URLs', () {
    expect(MediaUrlResolver.resolve(null, apiBaseUrl: api), isNull);
    expect(
      MediaUrlResolver.resolve('data:image/png;base64,abc', apiBaseUrl: api),
      isNull,
    );
  });
}
