import 'package:flutter_test/flutter_test.dart';
import 'package:nexamarket_mobile/core/formatters/price_formatter.dart';

void main() {
  test('formats Kenyan shilling prices consistently with the web UI', () {
    expect(PriceFormatter.kes(5), 'KSh 5');
    expect(PriceFormatter.kes(100000), 'KSh 100,000');
    expect(PriceFormatter.kes(1234.6), 'KSh 1,235');
  });
}
