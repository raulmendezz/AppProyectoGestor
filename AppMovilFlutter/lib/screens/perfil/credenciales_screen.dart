import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/navigation/cerrar_sesion.dart';
import 'package:app_proyecto/providers/auth_provider.dart';

class CredencialesScreen extends StatefulWidget {
  const CredencialesScreen({super.key});

  @override
  State<CredencialesScreen> createState() => _CredencialesScreenState();
}

class _CredencialesScreenState extends State<CredencialesScreen> {
  final _formulario = GlobalKey<FormState>();
  final _username = TextEditingController();
  final _actual = TextEditingController();
  final _nueva = TextEditingController();
  final _confirmacion = TextEditingController();
  late final String _usernameOriginal;
  bool _guardando = false;
  bool _mostrarActual = false;
  bool _mostrarNueva = false;
  bool _mostrarConfirmacion = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _usernameOriginal = context.read<AuthProvider>().usuario!.username;
    _username.text = _usernameOriginal;
  }

  @override
  void dispose() {
    _username.dispose();
    _actual.dispose();
    _nueva.dispose();
    _confirmacion.dispose();
    super.dispose();
  }

  Future<void> _guardar() async {
    if (_guardando || !_formulario.currentState!.validate()) return;
    final nombre = _username.text.trim();
    if (nombre == _usernameOriginal && _nueva.text.isEmpty) {
      setState(
        () => _error = 'Cambia el usuario o escribe una nueva contraseña.',
      );
      return;
    }
    setState(() {
      _guardando = true;
      _error = null;
    });
    final error = await context.read<AuthProvider>().cambiarCredenciales(
      _actual.text,
      nuevoUsername: nombre == _usernameOriginal ? null : nombre,
      nuevaPassword: _nueva.text.isEmpty ? null : _nueva.text,
    );
    if (!mounted) return;
    setState(() => _guardando = false);
    if (error != null) {
      // No conservamos la contraseña actual tras un intento fallido.
      _actual.clear();
      setState(() => _error = error);
      return;
    }
    _actual.clear();
    _nueva.clear();
    _confirmacion.clear();
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('Credenciales actualizadas. Inicia sesión de nuevo.'),
      ),
    );
    cerrarSesionYVolverAlLogin(context);
  }

  InputDecoration _decoracionPassword(
    String etiqueta,
    bool visible,
    VoidCallback alternar,
  ) {
    return InputDecoration(
      labelText: etiqueta,
      border: const OutlineInputBorder(),
      suffixIcon: IconButton(
        tooltip: '${visible ? 'Ocultar' : 'Mostrar'} ${etiqueta.toLowerCase()}',
        onPressed: _guardando ? null : alternar,
        icon: Icon(visible ? Icons.visibility_off : Icons.visibility),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: !_guardando,
      child: Scaffold(
        appBar: AppBar(
          title: const Text('Usuario y contraseña'),
          backgroundColor: const Color(0xFF1C3A70),
          foregroundColor: Colors.white,
          automaticallyImplyLeading: !_guardando,
        ),
        body: Form(
          key: _formulario,
          child: ListView(
            padding: const EdgeInsets.all(24),
            children: [
              const Text(
                'Puedes cambiar tu usuario, tu contraseña o ambos. Al guardar tendrás que iniciar sesión de nuevo.',
              ),
              const SizedBox(height: 24),
              TextFormField(
                controller: _username,
                enabled: !_guardando,
                autocorrect: false,
                decoration: const InputDecoration(
                  labelText: 'Nombre de usuario',
                  border: OutlineInputBorder(),
                ),
                validator: (valor) {
                  final nombre = valor?.trim() ?? '';
                  if (nombre.isEmpty) return 'Escribe un nombre de usuario.';
                  if (nombre.length > 50) {
                    return 'El usuario no puede superar 50 caracteres.';
                  }
                  return null;
                },
              ),
              const SizedBox(height: 20),
              TextFormField(
                controller: _actual,
                enabled: !_guardando,
                obscureText: !_mostrarActual,
                autocorrect: false,
                enableSuggestions: false,
                decoration: _decoracionPassword(
                  'Contraseña actual',
                  _mostrarActual,
                  () => setState(() => _mostrarActual = !_mostrarActual),
                ),
                validator: (valor) => valor == null || valor.trim().isEmpty
                    ? 'Introduce tu contraseña actual.'
                    : null,
              ),
              const SizedBox(height: 20),
              TextFormField(
                controller: _nueva,
                enabled: !_guardando,
                obscureText: !_mostrarNueva,
                autocorrect: false,
                enableSuggestions: false,
                decoration:
                    _decoracionPassword(
                      'Nueva contraseña',
                      _mostrarNueva,
                      () => setState(() => _mostrarNueva = !_mostrarNueva),
                    ).copyWith(
                      helperText: 'Déjala vacía para conservar tu contraseña.',
                    ),
                validator: (valor) {
                  if (valor == null || valor.isEmpty) return null;
                  if (valor.trim().isEmpty) {
                    return 'La contraseña no puede contener solo espacios.';
                  }
                  if (utf8.encode(valor).length > 72) {
                    return 'La contraseña no puede superar 72 bytes en UTF-8.';
                  }
                  return null;
                },
              ),
              const SizedBox(height: 20),
              TextFormField(
                controller: _confirmacion,
                enabled: !_guardando,
                obscureText: !_mostrarConfirmacion,
                autocorrect: false,
                enableSuggestions: false,
                decoration: _decoracionPassword(
                  'Repetir nueva contraseña',
                  _mostrarConfirmacion,
                  () => setState(
                    () => _mostrarConfirmacion = !_mostrarConfirmacion,
                  ),
                ),
                validator: (valor) => valor != _nueva.text
                    ? 'Las contraseñas nuevas no coinciden.'
                    : null,
              ),
              if (_error != null) ...[
                const SizedBox(height: 20),
                Text(
                  _error!,
                  style: TextStyle(color: Theme.of(context).colorScheme.error),
                ),
              ],
              const SizedBox(height: 24),
              FilledButton.icon(
                onPressed: _guardando ? null : _guardar,
                icon: _guardando
                    ? const SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : const Icon(Icons.save_outlined),
                label: Text(
                  _guardando
                      ? 'Guardando…'
                      : 'Guardar y volver al inicio de sesión',
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
