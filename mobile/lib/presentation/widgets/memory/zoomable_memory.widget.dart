import 'package:flutter/material.dart';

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
    if (_controller.value.getMaxScaleOnAxis() <= _zoomedThreshold) {
      _controller.value = Matrix4.identity();
    }
  }

  @override
  Widget build(BuildContext context) {
    return InteractiveViewer(
      transformationController: _controller,
      scaleEnabled: widget.enabled,
      panEnabled: _zoomed,
      minScale: 1.0,
      maxScale: 6.0,
      clipBehavior: Clip.hardEdge,
      onInteractionEnd: _onInteractionEnd,
      child: widget.child,
    );
  }
}
