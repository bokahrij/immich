import 'package:flutter_test/flutter_test.dart';
import 'package:immich_mobile/utils/camera_names.utils.dart';

void main() {
  const phones = {'xq-dq72': 'Sony Xperia 1 V', 'sm-s918b': 'Samsung Galaxy S23 Ultra'};

  final cases = {
    ('SONY', 'ILCE-6700'): 'Sony A6700',
    ('SONY', 'ILCE-7RM4A'): 'Sony A7R IVa',
    ('SONY', 'ILCE-7M3'): 'Sony A7 III',
    ('SONY', 'ILCE-7CM2'): 'Sony A7C II',
    ('SONY', 'ILCA-77M2'): 'Sony A77 II',
    ('SONY', 'SLT-A58'): 'Sony A58',
    ('SONY', 'DSC-HX200V'): 'Sony Cyber-shot DSC-HX200V',
    ('SONY', 'DSC-RX100M7'): 'Sony Cyber-shot DSC-RX100 VII',
    ('SONY', 'ZV-E10M2'): 'Sony ZV-E10 II',
    ('SONY', 'ILME-FX3'): 'Sony FX3',
    ('Sony', 'XQ-DQ72'): 'Sony Xperia 1 V',
    ('samsung', 'SM-S918B'): 'Samsung Galaxy S23 Ultra',
    ('Panasonic', 'DC-GH5M2'): 'Panasonic Lumix GH5 II',
    ('Panasonic', 'DMC-FZ1000'): 'Panasonic Lumix FZ1000',
    ('OLYMPUS CORPORATION', 'E-M1MarkII'): 'Olympus OM-D E-M1 Mark II',
    ('OLYMPUS IMAGING CORP.', 'E-PL7'): 'Olympus PEN E-PL7',
    ('OM Digital Solutions', 'OM-1MarkII'): 'OM System OM-1 Mark II',
    ('NIKON CORPORATION', 'NIKON Z 6_2'): 'Nikon Z6 II',
    ('NIKON CORPORATION', 'NIKON Z f'): 'Nikon Zf',
    ('NIKON CORPORATION', 'NIKON D850'): 'Nikon D850',
    ('NIKON', 'E5700'): 'Nikon Coolpix 5700',
    ('Canon', 'Canon EOS R6m2'): 'Canon EOS R6 Mark II',
    ('Canon', 'Canon EOS 5D Mark IV'): 'Canon EOS 5D Mark IV',
    ('DJI', 'FC3582'): 'DJI Mini 3 Pro',
    ('FUJIFILM', 'X-T5'): 'Fujifilm X-T5',
    ('Apple', 'iPhone 15 Pro'): 'Apple iPhone 15 Pro',
    ('Google', 'Pixel 8'): 'Google Pixel 8',
  };

  for (final MapEntry(key: (make, model), value: expected) in cases.entries) {
    test('$make $model', () => expect(friendlyCameraName(make, model, phones), expected));
  }

  test('name and model', () {
    expect(displayCameraName('SONY', 'ILCE-6700', CameraNameMode.nameAndModel, phones), 'Sony A6700 (SONY ILCE-6700)');
    expect(displayCameraName('Apple', 'iPhone 15 Pro', CameraNameMode.nameAndModel, phones), 'Apple iPhone 15 Pro');
    expect(displayCameraName('SONY', 'ILCE-6700', CameraNameMode.raw, phones), 'SONY ILCE-6700');
  });
}
