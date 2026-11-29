import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/config/api_config.dart';
import 'package:app_proyecto/navigation/cerrar_sesion.dart';
import 'package:app_proyecto/providers/tema_provider.dart';
import 'package:app_proyecto/widgets/common/configuracion_servidor_dialog.dart';
import 'package:app_proyecto/screens/perfil/credenciales_screen.dart';

class AjustesScreen extends StatelessWidget {
  const AjustesScreen({super.key});

  Future<void> _cambiarServidor(BuildContext context) async {
    final cambiado = await mostrarConfiguracionServidor(
      context,
      cerrarSesionAlGuardar: true,
    );
    if (cambiado && context.mounted) cerrarSesionYVolverAlLogin(context);
  }

  @override
  Widget build(BuildContext context) {
    final tema = context.watch<TemaProvider>();
    return Scaffold(
      appBar: AppBar(
        title: const Text('Ajustes'),
        backgroundColor: const Color(0xFF1C3A70),
        foregroundColor: Colors.white,
      ),
      body: ListView(
        padding: const EdgeInsets.all(24),
        children: [
          Text('Cuenta', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 12),
          Card(
            child: ListTile(
              leading: const Icon(Icons.manage_accounts_outlined),
              title: const Text('Usuario y contraseña'),
              subtitle: const Text('Cambiar tus credenciales de acceso'),
              trailing: const Icon(Icons.chevron_right),
              onTap: () => Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => const CredencialesScreen()),
              ),
            ),
          ),
          const SizedBox(height: 24),
          Text('Apariencia', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 12),
          Card(
            child: SwitchListTile(
              secondary: const Icon(Icons.dark_mode_outlined),
              title: const Text('Modo oscuro'),
              subtitle: const Text('Cambiar entre el tema claro y oscuro'),
              value: tema.esOscuro,
              onChanged: (_) => tema.alternar(),
            ),
          ),
          const SizedBox(height: 24),
          Text('Conexión', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 12),
          Card(
            child: ListTile(
              leading: const Icon(Icons.dns_outlined),
              title: const Text('Servidor'),
              subtitle: Text(ApiConfig.urlBase),
              trailing: const Icon(Icons.edit_outlined),
              onTap: () => _cambiarServidor(context),
            ),
          ),
        ],
      ),
    );
  }
}
