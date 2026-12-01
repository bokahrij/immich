import 'package:flutter/material.dart';

/// Lets a memory photo be pinch-zoomed in place.
///
/// While zoomed in, [onZoomChanged] reports `true` so the memory page can stop
/// swiping between photos/memories and one-finger drags pan the photo instead.
/// Pinching back out to 1x hands swiping back to the page.
class ZoomableMemory extends StatefulWidget {
  final Widget child;
  final ValueChanged<bool> onZoomChanged;
  final bool enabled;

  const ZoomableMemory({super.key, required this.child, required this.onZoomChanged, this.enabled = true});

  @override
  State<ZoomableMemory> createState() => _ZoomableMemoryState();
}

class _ZoomableMemoryState extends State<ZoomableMemory> {
  static const _zoomedThreshold = 1.01;

  final _controller = TransformationController();
  bool _zoomed = false;

  @override
  void initState() {
    super.initState();
    _controller.addListener(_onTransform);
  }

  void _onTransform() {
    final zoomed = _controller.value.getMaxScaleOnAxis() > _zoomedThreshold;
    if (zoomed != _zoomed) {
      setState(() => _zoomed = zoomed);
      widget.onZoomChanged(zoomed);
    }
  }

  @override
  void dispose() {
    if (_zoomed) {
      widget.onZoomChanged(false);
    }
    _controller.removeListener(_onTransform);
    _controller.dispose();
    super.dispose();
  }

  void _onInteractionEnd(ScaleEndDetails _) {
    // Snap back cleanly when the user pinches out to (almost) 1x.
    if (_controller.value.getMaxScaleOnAxis() <= _zoomedThreshold) {
      _controller.value = Matrix4.identity();
    }
  }

  @override
  Widget build(BuildContext context) {
    return InteractiveViewer(
      transformationController: _controller,
      scaleEnabled: widget.enabled,
      // Only pan when zoomed, so normal swipes still move between photos.
      panEnabled: _zoomed,
      minScale: 1.0,
      maxScale: 6.0,
      clipBehavior: Clip.hardEdge,
      onInteractionEnd: _onInteractionEnd,
      child: widget.child,
    );
  }
}
