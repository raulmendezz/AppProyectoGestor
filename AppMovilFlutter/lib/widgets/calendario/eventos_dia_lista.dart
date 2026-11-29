import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/bloqueos_provider.dart';
import 'package:app_proyecto/providers/calendario_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/utils/utils.dart';
import 'package:app_proyecto/widgets/widgets.dart';

/// Lo que hay el día seleccionado: bloqueos y (para el profesor) su solicitud.
class EventosDiaLista extends StatelessWidget {
  final Future<void> Function() onReintentar;

  const EventosDiaLista({super.key, required this.onReintentar});

  @override
  Widget build(BuildContext context) {
    final dia = context.watch<CalendarioProvider>().diaSeleccionado;
    final bloqueosProvider = context.watch<BloqueosProvider>();
    final solicitudesProvider = context.watch<SolicitudesProvider>();
    final bloqueos = bloqueosProvider.bloqueosDelDia(dia);
    final esAdmin =
        context.watch<AuthProvider>().usuario?.rol == RolUsuario.admin;
    final solicitudes = esAdmin
        ? <SolicitudAsuntoPropio>[]
        : solicitudesProvider.solicitudesDelDia(dia);
    final vacio = bloqueos.isEmpty && solicitudes.isEmpty;
    final cargando =
        bloqueosProvider.estado == EstadoCarga.cargando ||
        (!esAdmin && solicitudesProvider.estado == EstadoCarga.cargando);
    final error = bloqueosProvider.estado == EstadoCarga.error
        ? bloqueosProvider.mensajeError
        : !esAdmin && solicitudesProvider.estado == EstadoCarga.error
        ? solicitudesProvider.mensajeError
        : null;

    // Se desplaza junto al mes: el calendario también cabe en pantallas bajas.
    return SliverPadding(
      padding: const EdgeInsets.all(24),
      sliver: SliverList.list(
        children: [
          Padding(
            padding: const EdgeInsets.only(bottom: 16),
            child: Text(
              '${fechaLarga(dia)} ${dia.year}',
              style: TextStyle(
                fontSize: 16,
                fontWeight: FontWeight.bold,
                color: Theme.of(context).colorScheme.primary,
              ),
            ),
          ),
          if (cargando)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 24),
              child: Column(
                children: [
                  CircularProgressIndicator(),
                  SizedBox(height: 12),
                  Text('Cargando calendario...'),
                ],
              ),
            )
          else if (error != null)
            Column(
              children: [
                Text(
                  error.isEmpty
                      ? 'No se ha podido cargar el calendario.'
                      : error,
                  textAlign: TextAlign.center,
                  style: TextStyle(color: Theme.of(context).colorScheme.error),
                ),
                const SizedBox(height: 12),
                ElevatedButton(
                  onPressed: onReintentar,
                  child: const Text('Reintentar'),
                ),
              ],
            )
          else if (vacio)
            const Padding(
              padding: EdgeInsets.only(top: 32),
              child: Column(
                children: [
                  Icon(Icons.event_available, size: 48, color: Colors.grey),
                  SizedBox(height: 8),
                  Text('Día libre', style: TextStyle(color: Colors.grey)),
                ],
              ),
            ),
          if (!cargando && error == null) ...[
            ...bloqueos.map((bloqueo) => BloqueoCard(bloqueo: bloqueo)),
            ...solicitudes.map(
              (solicitud) => SolicitudCard(solicitud: solicitud),
            ),
          ],
        ],
      ),
    );
  }
}
