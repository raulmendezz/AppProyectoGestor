import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/bloqueos_provider.dart';
import 'package:app_proyecto/providers/calendario_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/utils/utils.dart';
import 'package:app_proyecto/widgets/solicitudes/pedir_dia_sheet.dart';

class CalendarioCabecera extends StatelessWidget {
  const CalendarioCabecera({super.key});

  Future<void> _buscarFecha(BuildContext context) async {
    final calendario = context.read<CalendarioProvider>();
    final actual = calendario.diaSeleccionado;
    final fecha = await showDatePicker(
      context: context,
      initialDate: actual,
      firstDate: DateTime(actual.year - 10),
      lastDate: DateTime(actual.year + 10, 12, 31),
      helpText: 'Ir a una fecha',
    );
    if (fecha != null && context.mounted) calendario.seleccionarDia(fecha);
  }

  Future<void> _pedirDia(BuildContext context) async {
    final fecha = context.read<CalendarioProvider>().diaSeleccionado;
    final enviada = await showModalBottomSheet<bool>(
      context: context,
      isScrollControlled: true,
      builder: (_) => PedirDiaSheet(fechaInicial: fecha),
    );
    if (enviada == true && context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Solicitud enviada. Queda pendiente de aprobar.'),
        ),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final calendario = context.watch<CalendarioProvider>();
    final usuario = context.watch<AuthProvider>().usuario;
    final puedePedir =
        usuario?.rol == RolUsuario.profesor && usuario?.profesor != null;
    final estadoBloqueos = context.watch<BloqueosProvider>().estado;
    final estadoSolicitudes = context.watch<SolicitudesProvider>().estado;
    final datosListos = [estadoBloqueos, estadoSolicitudes].every(
      (estado) => estado == EstadoCarga.ok || estado == EstadoCarga.vacio,
    );

    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.white),
          onPressed: () => Navigator.pop(context),
        ),
        Expanded(
          child: InkWell(
            borderRadius: BorderRadius.circular(8),
            onTap: calendario.alternarPlegado,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Flexible(
                    child: Text(
                      nombreMes(calendario.mesVisible),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 20,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ),
                  Icon(
                    calendario.plegado
                        ? Icons.keyboard_arrow_down
                        : Icons.keyboard_arrow_up,
                    color: Colors.white,
                  ),
                ],
              ),
            ),
          ),
        ),
        Row(
          children: [
            IconButton(
              tooltip: 'Hoy',
              visualDensity: VisualDensity.compact,
              icon: const Icon(Icons.today, color: Colors.white),
              onPressed: calendario.irAHoy,
            ),
            IconButton(
              tooltip: 'Buscar fecha',
              visualDensity: VisualDensity.compact,
              icon: const Icon(Icons.search, color: Colors.white),
              onPressed: () => _buscarFecha(context),
            ),
            if (puedePedir)
              IconButton(
                tooltip: 'Pedir día',
                visualDensity: VisualDensity.compact,
                icon: const Icon(Icons.add_circle_outline, color: Colors.white),
                onPressed: datosListos ? () => _pedirDia(context) : null,
              ),
          ],
        ),
      ],
    );
  }
}
