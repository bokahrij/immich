import 'package:flutter/material.dart';

class ZoomableMemory extends StatefulWidget {
  final Widget child;
  final ValueChanged<bool> onZoomChanged;
  final VoidCallback? onTap;
  final bool enabled;

  const ZoomableMemory({super.key, required this.child, required this.onZoomChanged, this.onTap, this.enabled = true});

  @override
  State<ZoomableMemory> createState() => _ZoomableMemoryState();
}

class _ZoomableMemoryState extends State<ZoomableMemory> with SingleTickerProviderStateMixin {
  static const _zoomedThreshold = 1.01;
  static const _doubleTapScale = 2.5;

  final _controller = TransformationController();
  final _activePointers = <int>{};
  late final AnimationController _animation = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 220),
  )..addListener(_onAnimate);
  Matrix4Tween? _tween;
  Offset? _doubleTapPosition;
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
    _animation.dispose();
    _controller.removeListener(_updateLock);
    _controller.dispose();
    super.dispose();
  }

  void _onAnimate() {
    final tween = _tween;
    if (tween != null) {
      _controller.value = tween.evaluate(CurvedAnimation(parent: _animation, curve: Curves.easeOut));
    }
  }

  void _updateLock() {
    final locked = widget.enabled && (_activePointers.length > 1 || _isScaled);
    if (locked != _locked) {
      setState(() => _locked = locked);
      widget.onZoomChanged(locked);
    }
  }

  void _onPointerDown(PointerDownEvent event) {
    _animation.stop();
    _activePointers.add(event.pointer);
    _updateLock();
  }

  void _onPointerUp(PointerEvent event) {
    _activePointers.remove(event.pointer);
    if (_activePointers.isEmpty && !_isScaled && !_animation.isAnimating) {
      _controller.value = Matrix4.identity();
    }
    _updateLock();
  }

  void _onDoubleTap() {
    final position = _doubleTapPosition;
    if (!widget.enabled || position == null) {
      return;
    }

    final Matrix4 target;
    if (_isScaled) {
      target = Matrix4.identity();
    } else {
      target = Matrix4.identity()
        ..translateByDouble(-position.dx * (_doubleTapScale - 1), -position.dy * (_doubleTapScale - 1), 0, 1)
        ..scaleByDouble(_doubleTapScale, _doubleTapScale, 1, 1);
    }

    _tween = Matrix4Tween(begin: _controller.value, end: target);
    _animation.forward(from: 0);
  }

  @override
  Widget build(BuildContext context) {
    return Listener(
      onPointerDown: _onPointerDown,
      onPointerUp: _onPointerUp,
      onPointerCancel: _onPointerUp,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: _locked ? null : widget.onTap,
        onDoubleTapDown: (details) => _doubleTapPosition = details.localPosition,
        onDoubleTap: _onDoubleTap,
        child: InteractiveViewer(
          transformationController: _controller,
          scaleEnabled: widget.enabled,
          panEnabled: _locked,
          minScale: 1.0,
          maxScale: 6.0,
          clipBehavior: Clip.hardEdge,
          child: widget.child,
        ),
      ),
    );
  }
}
