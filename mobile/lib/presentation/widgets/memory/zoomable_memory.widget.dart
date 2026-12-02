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
  final _activePointers = <int>{};
  bool _locked = false;

  bool get _isScaled => _controller.value.getMaxScaleOnAxis() > _zoomedThreshold;

  @override
  void initState() {
    super.initState();
    _controller.addListener(_updateLock);
  }

  @override
  void dispose() {
    if (_locked) {
      widget.onZoomChanged(false);
    }
    _controller.removeListener(_updateLock);
    _controller.dispose();
    super.dispose();
  }

  void _updateLock() {
    final locked = widget.enabled && (_activePointers.length > 1 || _isScaled);
    if (locked != _locked) {
      setState(() => _locked = locked);
      widget.onZoomChanged(locked);
    }
  }

  void _onPointerDown(PointerDownEvent event) {
    _activePointers.add(event.pointer);
    _updateLock();
  }

  void _onPointerUp(PointerEvent event) {
    _activePointers.remove(event.pointer);
    if (_activePointers.isEmpty && !_isScaled) {
      _controller.value = Matrix4.identity();
    }
    _updateLock();
  }

  @override
  Widget build(BuildContext context) {
    return Listener(
      onPointerDown: _onPointerDown,
      onPointerUp: _onPointerUp,
      onPointerCancel: _onPointerUp,
      child: InteractiveViewer(
        transformationController: _controller,
        scaleEnabled: widget.enabled,
        panEnabled: _locked,
        minScale: 1.0,
        maxScale: 6.0,
        clipBehavior: Clip.hardEdge,
        child: widget.child,
      ),
    );
  }
}
