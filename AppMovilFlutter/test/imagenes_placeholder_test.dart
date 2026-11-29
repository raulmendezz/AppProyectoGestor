import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:app_proyecto/widgets/common/imagen_con_placeholder.dart';

class _ImagenRetardada extends CachingAssetBundle {
  final datos = Completer<ByteData>();
  int peticiones = 0;

  @override
  Future<ByteData> load(String key) {
    if (key == 'assets/images/logo.png') {
      peticiones++;
      return datos.future;
    }
    return rootBundle.load(key);
  }
}

void main() {
  Future<void> abrir(WidgetTester tester, _ImagenRetardada bundle) async {
    await tester.runAsync(() => AssetManifest.loadFromAssetBundle(bundle));
    await tester.pumpWidget(
      MaterialApp(
        home: Center(
          child: SizedBox(
            width: 120,
            height: 120,
            child: DefaultAssetBundle(
              bundle: bundle,
              child: const ImagenConPlaceholder(ruta: 'assets/images/logo.png'),
            ),
          ),
        ),
      ),
    );
    await tester.pump();
    expect(bundle.peticiones, 1);
  }

  testWidgets(
    'muestra un placeholder hasta que llega la imagen y conserva su espacio',
    (tester) async {
      final bundle = _ImagenRetardada();
      await abrir(tester, bundle);
      expect(find.byIcon(Icons.image_outlined), findsOneWidget);
      expect(
        tester.getSize(find.byType(ImagenConPlaceholder)),
        const Size(120, 120),
      );
      await tester.runAsync(() async {
        bundle.datos.complete(await rootBundle.load('assets/images/logo.png'));
        await precacheImage(
          AssetImage('assets/images/logo.png', bundle: bundle),
          tester.element(find.byType(ImagenConPlaceholder)),
        );
      });
      await tester.pumpAndSettle();
      expect(find.byIcon(Icons.image_outlined), findsNothing);
      expect(find.byType(RawImage), findsOneWidget);
      expect(
        tester.getSize(find.byType(ImagenConPlaceholder)),
        const Size(120, 120),
      );
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'si falla la imagen muestra una alternativa sin excepcion ni cambio de tamaño',
    (tester) async {
      final bundle = _ImagenRetardada();
      await abrir(tester, bundle);
      bundle.datos.completeError(StateError('Fallo de imagen ficticio'));
      await tester.pumpAndSettle();
      expect(find.byIcon(Icons.broken_image_outlined), findsOneWidget);
      expect(
        tester.getSize(find.byType(ImagenConPlaceholder)),
        const Size(120, 120),
      );
      expect(tester.takeException(), isNull);
    },
  );

  for (final ruta in [
    'assets/images/logo.png',
    'assets/images/icono_app.png',
  ]) {
    testWidgets('el logo real $ruta sigue cargando', (tester) async {
      await tester.pumpWidget(
        MaterialApp(
          home: Center(
            child: SizedBox(
              width: 120,
              height: 120,
              child: ImagenConPlaceholder(ruta: ruta),
            ),
          ),
        ),
      );
      await tester.runAsync(
        () => precacheImage(
          AssetImage(ruta),
          tester.element(find.byType(ImagenConPlaceholder)),
        ),
      );
      await tester.pumpAndSettle();
      expect(find.byType(RawImage), findsOneWidget);
      expect(find.byIcon(Icons.broken_image_outlined), findsNothing);
      expect(tester.takeException(), isNull);
    });
  }
}
