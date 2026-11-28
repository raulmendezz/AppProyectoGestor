import 'package:flutter/material.dart';
import 'package:app_proyecto/config/api_config.dart';

// Devuelve true únicamente si se ha guardado una dirección diferente.
Future<bool> mostrarConfiguracionServidor(
  BuildContext context, {
  bool cerrarSesionAlGuardar = false,
}) async {
  return await showDialog<bool>(
        context: context,
        barrierDismissible: false,
        builder: (_) => _ConfiguracionServidorDialog(
          cerrarSesionAlGuardar: cerrarSesionAlGuardar,
        ),
      ) ??
      false;
}

class _ConfiguracionServidorDialog extends StatefulWidget {
  final bool cerrarSesionAlGuardar;

  const _ConfiguracionServidorDialog({required this.cerrarSesionAlGuardar});

  @override
  State<_ConfiguracionServidorDialog> createState() =>
      _ConfiguracionServidorDialogState();
}

class _ConfiguracionServidorDialogState
    extends State<_ConfiguracionServidorDialog> {
  final _formKey = GlobalKey<FormState>();
  final _controller = TextEditingController(text: ApiConfig.urlBase);
  bool _guardando = false;
  String? _error;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  String? _validarUrl(String? valor) {
    final uri = Uri.tryParse(valor?.trim() ?? '');
    if (uri == null ||
        !['http', 'https'].contains(uri.scheme) ||
        uri.host.isEmpty ||
        uri.userInfo.isNotEmpty ||
        uri.hasQuery ||
        uri.hasFragment) {
      return 'Usa una URL como http://192.168.1.10:8080';
    }
    return null;
  }

  Future<void> _guardar() async {
    if (_guardando || !_formKey.currentState!.validate()) return;
    final url = _controller.text.trim().replaceFirst(RegExp(r'/+$'), '');
    final anterior = ApiConfig.urlBase;
    if (url == anterior) {
      Navigator.pop(context, false);
      return;
    }
    setState(() {
      _guardando = true;
      _error = null;
    });
    try {
      await ApiConfig.guardarUrl(url);
      if (mounted) Navigator.pop(context, true);
    } catch (_) {
      ApiConfig.urlBase = anterior;
      if (mounted) {
        setState(() {
          _guardando = false;
          _error = 'No se pudo guardar la dirección. Vuelve a intentarlo.';
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: !_guardando,
      child: AlertDialog(
        title: const Text('URL del servidor'),
        content: SingleChildScrollView(
          child: Form(
            key: _formKey,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Introduce la dirección del servidor al que conectarse.',
                ),
                if (widget.cerrarSesionAlGuardar) ...[
                  const SizedBox(height: 12),
                  const Text(
                    'Si cambias el servidor, se cerrará la sesión actual.',
                  ),
                ],
                const SizedBox(height: 16),
                TextFormField(
                  controller: _controller,
                  enabled: !_guardando,
                  decoration: const InputDecoration(
                    labelText: 'Dirección del servidor',
                    hintText: 'http://192.168.1.10:8080',
                    border: OutlineInputBorder(),
                    errorMaxLines: 3,
                  ),
                  keyboardType: TextInputType.url,
                  textInputAction: TextInputAction.done,
                  autocorrect: false,
                  enableSuggestions: false,
                  validator: _validarUrl,
                  onFieldSubmitted: (_) => _guardar(),
                ),
                if (_error != null) ...[
                  const SizedBox(height: 12),
                  Text(
                    _error!,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
        actions: [
          TextButton(
            onPressed: _guardando ? null : () => Navigator.pop(context, false),
            child: const Text('Cancelar'),
          ),
          TextButton(
            onPressed: _guardando ? null : _guardar,
            child: Text(
              _guardando
                  ? 'Guardando…'
                  : widget.cerrarSesionAlGuardar
                  ? 'Guardar y cerrar sesión'
                  : 'Guardar',
            ),
          ),
        ],
      ),
    );
  }
}
