import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/providers/calendario_provider.dart';
import 'package:app_proyecto/widgets/widgets.dart';

/// Recuadro azul del calendario. En vertical se pliega deslizando hacia arriba
/// y se despliega deslizando hacia abajo; en horizontal el gesto desplaza la página.
class CalendarioPanel extends StatelessWidget {
  const CalendarioPanel({super.key});

  static const double _velocidadMinima = 150;

  @override
  Widget build(BuildContext context) {
    final calendario = context.read<CalendarioProvider>();

    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      // En horizontal dejamos el arrastre al scroll para poder ver el mes completo.
      // El botón y la cabecera siguen permitiendo plegar y desplegar el calendario.
      onVerticalDragEnd:
          MediaQuery.orientationOf(context) == Orientation.portrait
          ? (detalles) {
              final velocidad = detalles.primaryVelocity ?? 0;
              if (velocidad < -_velocidadMinima) calendario.plegar();
              if (velocidad > _velocidadMinima) calendario.desplegar();
            }
          : null,
      child: Container(
        decoration: const BoxDecoration(
          color: Color(0xFF1C3A70),
          borderRadius: BorderRadius.vertical(bottom: Radius.circular(30)),
        ),
        child: SafeArea(
          bottom: false,
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 560),
              child: const Padding(
                padding: EdgeInsets.fromLTRB(16, 12, 16, 8),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    CalendarioCabecera(),
                    CalendarioNavegacion(),
                    SizedBox(height: 8),
                    CalendarioDiasSemana(),
                    SizedBox(height: 8),
                    CalendarioCuadricula(),
                    CalendarioBotonPlegar(),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
