import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/config/setup_config.dart';

void main() {
  test('appVersionName strips the Flutter build suffix', () {
    SetupConf.appVersion = '1.2.21+3';

    expect(SetupConf.appVersionName, '1.2.21');
  });
}
