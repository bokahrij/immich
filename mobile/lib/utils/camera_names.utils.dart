import 'dart:convert';

import 'package:flutter/services.dart';
import 'package:hooks_riverpod/hooks_riverpod.dart';
import 'package:immich_mobile/utils/camera.utils.dart';

enum CameraNameMode { raw, name, nameAndModel }

final cameraNamesProvider = FutureProvider<Map<String, String>>((ref) async {
  final json = await rootBundle.loadString('assets/camera_names.json');
  return (jsonDecode(json) as Map<String, dynamic>).cast<String, String>();
});

const _brands = {
  'sony': 'Sony',
  'nikon': 'Nikon',
  'canon': 'Canon',
  'olympus': 'Olympus',
  'om': 'OM System',
  'fujifilm': 'Fujifilm',
  'fuji': 'Fujifilm',
  'panasonic': 'Panasonic',
  'leica': 'Leica',
  'eastman': 'Kodak',
  'kodak': 'Kodak',
  'casio': 'Casio',
  'pentax': 'Pentax',
  'ricoh': 'Ricoh',
  'samsung': 'Samsung',
  'huawei': 'Huawei',
  'honor': 'Honor',
  'xiaomi': 'Xiaomi',
  'motorola': 'Motorola',
  'lge': 'LG',
  'lg': 'LG',
  'google': 'Google',
  'oneplus': 'OnePlus',
  'oppo': 'OPPO',
  'hmd': 'Nokia',
  'nokia': 'Nokia',
  'asus': 'ASUS',
  'htc': 'HTC',
  'hasselblad': 'Hasselblad',
  'gopro': 'GoPro',
  'dji': 'DJI',
  'apple': 'Apple',
  'sigma': 'Sigma',
  'minolta': 'Minolta',
  'konica': 'Konica Minolta',
};

const _dji = {
  'FC200': 'Phantom 2 Vision',
  'FC300S': 'Phantom 3 Advanced',
  'FC300X': 'Phantom 3 Professional',
  'FC300C': 'Phantom 3 Standard',
  'FC330': 'Phantom 4',
  'FC6310': 'Phantom 4 Pro',
  'FC6310S': 'Phantom 4 Pro V2.0',
  'FC6510': 'Inspire 2 (Zenmuse X4S)',
  'FC6520': 'Inspire 2 (Zenmuse X5S)',
  'FC220': 'Mavic Pro',
  'FC1102': 'Spark',
  'FC2103': 'Mavic Air',
  'FC2204': 'Mavic 2 Zoom',
  'L1D-20C': 'Mavic 2 Pro',
  'FC3170': 'Mavic Air 2',
  'FC3411': 'Air 2S',
  'FC7203': 'Mavic Mini',
  'FC7303': 'Mini 2',
  'FC7503': 'Mini SE',
  'FC3582': 'Mini 3 Pro',
  'FC3682': 'Mini 3',
  'FC8482': 'Mini 4 Pro',
  'FC9113': 'Air 3',
  'L2D-20C': 'Mavic 3',
  'FC4170': 'Mavic 3 Classic',
  'FC4382': 'Mavic 3 Pro',
  'FC3305': 'FPV',
  'FC8282': 'Avata',
  'FC8284': 'Avata 2',
  'HG310': 'Osmo',
  'OT110': 'Osmo Pocket',
  'FC7403': 'Pocket 2',
  'AC001': 'Osmo Action',
  'AC002': 'Action 2',
  'AC003': 'Osmo Action 3',
  'AC004': 'Osmo Action 4',
  'FC1202': 'Osmo Mobile',
};

const _romans = ['', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X'];

String _roman(String digits) {
  final n = int.tryParse(digits) ?? 0;
  return n > 0 && n < _romans.length ? _romans[n] : digits;
}

String? _brandFor(String make) {
  final words = make.toLowerCase().split(RegExp(r'[\s,.]+')).where((w) => w.isNotEmpty);
  for (final word in words) {
    final brand = _brands[word];
    if (brand != null) {
      return brand;
    }
  }
  return null;
}

String _stripBrand(String model, String make, String? brand) {
  final candidates = {
    ...make.toLowerCase().split(RegExp(r'\s+')).where((w) => w.length > 1),
    if (brand != null) brand.toLowerCase(),
  };
  final lower = model.toLowerCase();
  for (final word in candidates) {
    if (lower.startsWith('$word ')) {
      return model.substring(word.length + 1).trim();
    }
  }
  return model;
}

String? _sony(String model) {
  final upper = model.toUpperCase();
  RegExpMatch? m;
  if ((m = RegExp(r'^ILCE-(\d+)([A-Z]*?)(?:M(\d+)(A?))?$').firstMatch(upper)) != null) {
    final mark = m!.group(3) != null ? ' ${_roman(m.group(3)!)}${m.group(4)!.toLowerCase()}' : '';
    return 'A${m.group(1)}${m.group(2)}$mark';
  }
  if ((m = RegExp(r'^ILCE-QX(\d+)$').firstMatch(upper)) != null) {
    return 'QX${m!.group(1)}';
  }
  if ((m = RegExp(r'^ILCA-(\d+)(?:M(\d+))?$').firstMatch(upper)) != null) {
    return 'A${m!.group(1)}${m.group(2) != null ? ' ${_roman(m.group(2)!)}' : ''}';
  }
  if ((m = RegExp(r'^(?:SLT|DSLR)-A(\d+)[A-Z]*$').firstMatch(upper)) != null) {
    return 'A${m!.group(1)}';
  }
  if ((m = RegExp(r'^ILME-([A-Z]+\d+)[A-Z]?$').firstMatch(upper)) != null) {
    return m!.group(1);
  }
  if ((m = RegExp(r'^ZV-([A-Z0-9]+?)(?:M(\d+))?$').firstMatch(upper)) != null) {
    return 'ZV-${m!.group(1)}${m.group(2) != null ? ' ${_roman(m.group(2)!)}' : ''}';
  }
  if ((m = RegExp(r'^DSC-(RX\d+R?)M(\d+)$').firstMatch(upper)) != null) {
    return 'Cyber-shot DSC-${m!.group(1)} ${_roman(m.group(2)!)}';
  }
  if (upper.startsWith('DSC-')) {
    return 'Cyber-shot $model';
  }
  if (RegExp(r'^(?:HDR|FDR|DCR|HXR)-').hasMatch(upper)) {
    return 'Handycam $model';
  }
  return null;
}

String? _panasonic(String model) {
  final m = RegExp(r'^(?:DMC|DC)-([A-Z0-9]+?)(?:M(\d)([A-Z]?))?$').firstMatch(model.toUpperCase());
  if (m == null) {
    return null;
  }
  final mark = m.group(2) != null ? ' ${_roman(m.group(2)!)}${m.group(3)}' : '';
  return 'Lumix ${m.group(1)}$mark';
}

String _markSpacing(String model) => model.replaceAllMapped(
  RegExp(r'\s*Mark\s*([IVX]+)', caseSensitive: false),
  (m) => ' Mark ${m.group(1)!.toUpperCase()}',
);

String? _olympus(String model) {
  final upper = model.toUpperCase();
  if (upper.startsWith('E-M')) {
    return 'OM-D ${_markSpacing(model)}';
  }
  if (RegExp(r'^E-P(L)?\d').hasMatch(upper)) {
    return 'PEN $model';
  }
  if (upper.startsWith('TG-')) {
    return 'Tough $model';
  }
  return null;
}

String? _nikon(String model) {
  RegExpMatch? m;
  if ((m = RegExp(r'^Z\s*(\d+|f|fc)(?:_(\d))?$', caseSensitive: false).firstMatch(model)) != null) {
    return 'Z${m!.group(1)}${m.group(2) != null ? ' ${_roman(m.group(2)!)}' : ''}';
  }
  if ((m = RegExp(r'^COOLPIX\s*(.+)$', caseSensitive: false).firstMatch(model)) != null) {
    return 'Coolpix ${m!.group(1)}';
  }
  if ((m = RegExp(r'^E(\d{3,4})$').firstMatch(model)) != null) {
    return 'Coolpix ${m!.group(1)}';
  }
  return null;
}

String? _canon(String model) {
  final m = RegExp(r'^(.*\d)\s*m(\d)$').firstMatch(model);
  if (m == null) {
    return null;
  }
  return '${m.group(1)} Mark ${_roman(m.group(2)!)}';
}

String? friendlyCameraName(String? make, String? model, Map<String, String> phones) {
  final rawMake = make?.trim() ?? '';
  final rawModel = model?.trim() ?? '';
  if (rawModel.isEmpty) {
    return rawMake.isEmpty ? null : (_brandFor(rawMake) ?? rawMake);
  }

  final phone = phones[rawModel.toLowerCase()];
  if (phone != null) {
    return phone;
  }

  final brand = _brandFor(rawMake) ?? _brandFor(rawModel.split(' ').first);
  final stripped = _stripBrand(rawModel, rawMake, brand);
  final friendly = switch (brand) {
    'Sony' => _sony(stripped),
    'Panasonic' => _panasonic(stripped),
    'Olympus' => _olympus(stripped),
    'OM System' => stripped.toUpperCase().startsWith('TG-') ? 'Tough $stripped' : _markSpacing(stripped),
    'Nikon' => _nikon(stripped),
    'Canon' => _canon(stripped),
    'DJI' => _dji[stripped.toUpperCase()],
    _ => null,
  };

  if (brand == null) {
    return getCameraName(rawMake, rawModel);
  }
  return '$brand ${friendly ?? stripped}';
}

String? displayCameraName(String? make, String? model, CameraNameMode mode, Map<String, String>? phones) {
  final raw = getCameraName(make, model);
  if (mode == CameraNameMode.raw || phones == null || raw == null) {
    return raw;
  }
  final friendly = friendlyCameraName(make, model, phones) ?? raw;
  if (mode == CameraNameMode.name || friendly.toLowerCase() == raw.toLowerCase()) {
    return friendly;
  }
  return '$friendly ($raw)';
}
