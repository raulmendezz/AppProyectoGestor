import 'package:flutter/material.dart';

// Reserva el espacio del logo mientras se carga y muestra una alternativa si falla.
class ImagenConPlaceholder extends StatelessWidget {
  final String ruta;
  final BoxFit fit;

  const ImagenConPlaceholder({
    super.key,
    required this.ruta,
    this.fit = BoxFit.cover,
  });

  Widget _alternativa(BuildContext context, {bool error = false}) {
    return Semantics(
      label: error ? 'Imagen no disponible' : 'Cargando imagen',
      child: ColoredBox(
        color: Theme.of(context).colorScheme.surfaceContainerHighest,
        child: Center(
          child: Icon(
            error ? Icons.broken_image_outlined : Icons.image_outlined,
            size: 40,
            color: Theme.of(context).colorScheme.onSurfaceVariant,
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Image.asset(
      ruta,
      fit: fit,
      frameBuilder: (context, imagen, frame, cargaSincrona) =>
          cargaSincrona || frame != null ? imagen : _alternativa(context),
      errorBuilder: (context, error, stackTrace) =>
          _alternativa(context, error: true),
    );
  }
}
