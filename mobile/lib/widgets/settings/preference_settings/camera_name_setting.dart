import 'package:flutter/material.dart';
import 'package:flutter_hooks/flutter_hooks.dart';
import 'package:immich_mobile/generated/translations.g.dart';
import 'package:immich_mobile/services/app_settings.service.dart';
import 'package:immich_mobile/utils/camera_names.utils.dart';
import 'package:immich_mobile/utils/hooks/app_settings_update_hook.dart';
import 'package:immich_ui/immich_ui.dart';

class CameraNameSetting extends HookWidget {
  const CameraNameSetting({super.key});

  @override
  Widget build(BuildContext context) {
    final modeSetting = useAppSettingsState(AppSettingsEnum.cameraNameMode);
    final useName = useValueNotifier(modeSetting.value == CameraNameMode.name.index);
    final useNameAndModel = useValueNotifier(modeSetting.value == CameraNameMode.nameAndModel.index);

    void setMode(CameraNameMode mode) {
      modeSetting.value = mode.index;
      useName.value = mode == CameraNameMode.name;
      useNameAndModel.value = mode == CameraNameMode.nameAndModel;
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SettingGroupTitle(title: context.t.camera_names_title, icon: Icons.camera_alt_outlined),
        SettingsSwitchListTile(
          valueNotifier: useName,
          title: context.t.use_camera_name,
          subtitle: context.t.use_camera_name_description,
          onChanged: (enabled) => setMode(enabled ? CameraNameMode.name : CameraNameMode.raw),
        ),
        SettingsSwitchListTile(
          valueNotifier: useNameAndModel,
          title: context.t.use_camera_name_and_model,
          subtitle: context.t.use_camera_name_and_model_description,
          onChanged: (enabled) => setMode(enabled ? CameraNameMode.nameAndModel : CameraNameMode.raw),
        ),
      ],
    );
  }
}
