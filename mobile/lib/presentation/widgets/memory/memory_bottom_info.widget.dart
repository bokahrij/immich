import 'package:auto_route/auto_route.dart';
import 'package:flutter/material.dart';
import 'package:immich_mobile/domain/models/asset/base_asset.model.dart';
import 'package:immich_mobile/domain/models/events.model.dart';
import 'package:immich_mobile/domain/models/memory.model.dart';
import 'package:immich_mobile/domain/utils/event_stream.dart';
import 'package:immich_mobile/extensions/datetime_extensions.dart';
import 'package:immich_mobile/generated/translations.g.dart';
import 'package:immich_mobile/presentation/actions/action.widget.dart';
import 'package:immich_mobile/presentation/actions/share.action.dart';
import 'package:immich_mobile/presentation/actions/similar_photos.action.dart';
import 'package:immich_mobile/presentation/widgets/asset_viewer/asset_details.widget.dart';
import 'package:immich_mobile/presentation/widgets/memory/memory_title.widget.dart';
import 'package:immich_mobile/routing/router.dart';
import 'package:immich_ui/immich_ui.dart';
import 'package:intl/intl.dart';

class MemoryBottomInfo extends StatelessWidget {
  final Memory memory;
  final RemoteAsset asset;
  const MemoryBottomInfo({super.key, required this.memory, required this.asset});

  Future<void> _showDetails(BuildContext context) {
    return showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: Colors.transparent,
      builder: (_) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.6,
        minChildSize: 0.3,
        maxChildSize: 0.95,
        builder: (_, scrollController) => SingleChildScrollView(
          controller: scrollController,
          child: AssetDetails(asset: asset, minHeight: 0),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final df = DateFormat.yMMMMd(resolvedDateTimeLocale());
    final fileCreatedDate = asset.createdAt;
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            getMemoryTitle(context.t, memory, asset: asset),
            style: TextStyle(color: Colors.grey[400], fontSize: 13.0, fontWeight: FontWeight.w500),
          ),
          Text(
            df.format(fileCreatedDate.toLocal()),
            style: const TextStyle(color: Colors.white, fontSize: 15.0, fontWeight: FontWeight.w500),
          ),
          const SizedBox(height: 8),
          ImmichColorOverride(
            color: Colors.white,
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                const Expanded(
                  child: ActionColumnButton(action: ShareAction(source: .viewer)),
                ),
                Expanded(
                  child: ActionColumnButton(action: SimilarPhotosAction(assetId: asset.id)),
                ),
                Expanded(
                  child: ImmichColumnButton(
                    icon: Icons.info_outline,
                    label: context.t.details,
                    onPressed: () => _showDetails(context),
                  ),
                ),
                Expanded(
                  child: ImmichColumnButton(
                    icon: Icons.image_search,
                    label: context.t.view_in_timeline,
                    onPressed: () async {
                      await context.router.navigate(const TabShellRoute(children: [MainTimelineRoute()]));
                      EventStream.shared.emit(ScrollToDateEvent(fileCreatedDate.toLocal()));
                    },
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
