class CatalogCategory {
  const CatalogCategory({
    required this.id,
    required this.name,
    required this.slug,
    this.parentId,
    this.description,
    this.displayOrder = 0,
    this.active = true,
  });

  factory CatalogCategory.fromJson(Map<String, dynamic> json) {
    return CatalogCategory(
      id: _asInt(json['id']),
      parentId: json['parentId'] == null ? null : _asInt(json['parentId']),
      name: json['name']?.toString() ?? '',
      slug: json['slug']?.toString() ?? '',
      description: json['description']?.toString(),
      displayOrder: _asInt(json['displayOrder']),
      active: json['active'] != false,
    );
  }

  final int id;
  final int? parentId;
  final String name;
  final String slug;
  final String? description;
  final int displayOrder;
  final bool active;
}

class CatalogVariant {
  const CatalogVariant({
    required this.id,
    required this.sku,
    required this.name,
    required this.price,
    required this.availableQuantity,
    required this.attributes,
  });

  factory CatalogVariant.fromJson(Map<String, dynamic> json) {
    return CatalogVariant(
      id: _asInt(json['id']),
      sku: json['sku']?.toString() ?? '',
      name: json['name']?.toString() ?? '',
      price: _asDouble(json['price']),
      availableQuantity: _asInt(json['availableQuantity']),
      attributes: _stringMap(json['attributes']),
    );
  }

  final int id;
  final String sku;
  final String name;
  final double price;
  final int availableQuantity;
  final Map<String, String> attributes;
}

class CatalogProduct {
  const CatalogProduct({
    required this.id,
    required this.sellerName,
    required this.categoryName,
    required this.categorySlug,
    required this.name,
    required this.slug,
    required this.description,
    required this.price,
    required this.agentCommission,
    required this.fulfillmentType,
    required this.imageUrls,
    required this.attributes,
    required this.variants,
    required this.availableQuantity,
    this.publishedAt,
    this.shareUrl,
  });

  factory CatalogProduct.fromJson(Map<String, dynamic> json) {
    final images = json['imageUrls'];
    final variants = json['variants'];
    return CatalogProduct(
      id: _asInt(json['id']),
      sellerName: json['sellerName']?.toString() ?? '',
      categoryName: json['categoryName']?.toString() ?? '',
      categorySlug: json['categorySlug']?.toString() ?? '',
      name: json['name']?.toString() ?? '',
      slug: json['slug']?.toString() ?? '',
      description: json['description']?.toString() ?? '',
      price: _asDouble(json['price']),
      agentCommission: _asDouble(json['agentCommission']),
      fulfillmentType: json['fulfillmentType']?.toString() ?? '',
      imageUrls: images is List
          ? images.map((item) => item.toString()).toList(growable: false)
          : const [],
      attributes: _stringMap(json['attributes']),
      variants: variants is List
          ? variants
                .whereType<Map>()
                .map(
                  (item) =>
                      CatalogVariant.fromJson(Map<String, dynamic>.from(item)),
                )
                .toList(growable: false)
          : const [],
      availableQuantity: _asInt(json['availableQuantity']),
      publishedAt: DateTime.tryParse(json['publishedAt']?.toString() ?? ''),
      shareUrl: json['shareUrl']?.toString(),
    );
  }

  final int id;
  final String sellerName;
  final String categoryName;
  final String categorySlug;
  final String name;
  final String slug;
  final String description;
  final double price;
  final double agentCommission;
  final String fulfillmentType;
  final List<String> imageUrls;
  final Map<String, String> attributes;
  final List<CatalogVariant> variants;
  final int availableQuantity;
  final DateTime? publishedAt;
  final String? shareUrl;

  bool get inStock => availableQuantity > 0;
}

class CatalogPage {
  const CatalogPage({
    required this.content,
    required this.page,
    required this.size,
    required this.totalElements,
    required this.totalPages,
    required this.last,
  });

  factory CatalogPage.fromJson(Map<String, dynamic> json) {
    final content = json['content'];
    return CatalogPage(
      content: content is List
          ? content
                .whereType<Map>()
                .map(
                  (item) =>
                      CatalogProduct.fromJson(Map<String, dynamic>.from(item)),
                )
                .toList(growable: false)
          : const [],
      page: _asInt(json['page']),
      size: _asInt(json['size']),
      totalElements: _asInt(json['totalElements']),
      totalPages: _asInt(json['totalPages']),
      last: json['last'] == true,
    );
  }

  final List<CatalogProduct> content;
  final int page;
  final int size;
  final int totalElements;
  final int totalPages;
  final bool last;
}

int _asInt(Object? value) => switch (value) {
  int number => number,
  num number => number.toInt(),
  _ => int.tryParse(value?.toString() ?? '') ?? 0,
};

double _asDouble(Object? value) => switch (value) {
  num number => number.toDouble(),
  _ => double.tryParse(value?.toString() ?? '') ?? 0,
};

Map<String, String> _stringMap(Object? value) {
  if (value is! Map) return const {};
  return value.map(
    (key, item) => MapEntry(key.toString(), item?.toString() ?? ''),
  );
}
