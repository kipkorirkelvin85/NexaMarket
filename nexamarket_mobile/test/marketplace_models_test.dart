import 'package:flutter_test/flutter_test.dart';
import 'package:nexamarket_mobile/features/marketplace/data/models/catalog_models.dart';

void main() {
  test('parses the public product detail contract safely', () {
    final product = CatalogProduct.fromJson({
      'id': 42,
      'sellerName': 'Nexa Seller',
      'categoryName': 'Vehicles',
      'categorySlug': 'vehicles',
      'name': 'Premio',
      'slug': 'premio',
      'description': 'A product description',
      'price': '100000.00',
      'agentCommission': 5000,
      'fulfillmentType': 'SELLER_DELIVERY',
      'imageUrls': ['/api/v1/media/product-images/9'],
      'attributes': {'condition': 'Used'},
      'variants': [
        {
          'id': 8,
          'sku': 'PREMIO-1',
          'name': 'Default',
          'price': 100000,
          'availableQuantity': 2,
          'attributes': {'colour': 'Silver'},
        },
      ],
      'availableQuantity': 2,
      'publishedAt': '2026-08-26T09:00:00Z',
      'shareUrl': 'https://nexamarket.example/products/premio',
    });

    expect(product.id, 42);
    expect(product.price, 100000);
    expect(product.inStock, isTrue);
    expect(product.imageUrls.single, '/api/v1/media/product-images/9');
    expect(product.variants.single.sku, 'PREMIO-1');
    expect(product.attributes['condition'], 'Used');
    expect(product.shareUrl, endsWith('/products/premio'));
  });

  test('parses paged catalogue metadata and nullable collections', () {
    final page = CatalogPage.fromJson({
      'content': <Object>[],
      'page': 1,
      'size': 12,
      'totalElements': 13,
      'totalPages': 2,
      'last': true,
    });

    expect(page.content, isEmpty);
    expect(page.page, 1);
    expect(page.totalElements, 13);
    expect(page.last, isTrue);
  });
}
