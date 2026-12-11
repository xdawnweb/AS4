import 'package:as4_dart_libraries/as4_dart_libraries.dart';

void check(bool condition, String label) {
  if (!condition) {
    throw StateError('Failed: $label');
  }
}

void main() {
  check(Vec2(3, 4).length == 5, 'Vec2 length');
  check(ColorRgba(1, 0, 0.5, 0.5).argb == 0x80ff0080, 'RGBA conversion');
  check(
      AssetPath('./images//hero.png').value == 'images/hero.png', 'asset path');

  final events = EventBus<String>();
  var delivered = '';
  final subscription = events.subscribe((value) => delivered = value);
  events.publish('ready');
  subscription.cancel();
  events.publish('ignored');
  check(delivered == 'ready' && events.listenerCount == 0, 'event bus');

  var created = 0;
  final pool = ObjectPool(() => created++, maxRetained: 1);
  final item = pool.acquire();
  pool.release(item);
  check(pool.acquire() == item && created == 1, 'object pool');

  final bounds = Aabb3(Vec3(0, 0, 0), Vec3(1, 1, 1));
  check(bounds.contains(Vec3(0.5, 0.5, 0.5)), 'AABB containment');
  check(bounds.intersects(Aabb3(Vec3(1, 1, 1), Vec3(2, 2, 2))),
      'AABB intersection');

  final mesh = MeshBuilder()
    ..addVertex(Vec3(0, 0, 0))
    ..addVertex(Vec3(1, 0, 0))
    ..addVertex(Vec3(0, 1, 0));
  mesh.addTriangle(0, 1, 2);
  check(mesh.build().triangleCount == 1, 'mesh builder');
  check(TimelineTrack(0, 10, 2).valueAt(1) == 5, 'timeline track');

  final loop = FixedStepGameLoop(
    stepSeconds: 0.1,
    maxFrameSeconds: 0.5,
    maxUpdatesPerFrame: 5,
  );
  var updates = 0;
  check(loop.advance(0.25, (_) => updates++).updates == 2, 'fixed-step loop');
  check(updates == 2, 'fixed-step callbacks');
  print('Dart library tests passed.');
}
