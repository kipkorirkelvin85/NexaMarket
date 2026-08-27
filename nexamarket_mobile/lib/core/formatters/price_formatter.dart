abstract final class PriceFormatter {
  static String kes(num value) {
    final rounded = value.round();
    final digits = rounded.abs().toString();
    final grouped = digits.replaceAllMapped(
      RegExp(r'\B(?=(\d{3})+(?!\d))'),
      (_) => ',',
    );
    return 'KSh ${rounded < 0 ? '-' : ''}$grouped';
  }
}
