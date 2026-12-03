package com.example.api_bloqueoDias.service;

import com.example.api_bloqueoDias.dto.ImportacionProfesoresDto;
import com.example.api_bloqueoDias.exception.ReglaNegocioException;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.util.*;

@Service
public class ProfesorImportacionService {
    private static final Set<String> CAMPOS = Set.of("nombre", "apellidos", "dni", "cp", "localidad",
            "telefono", "direccion", "cuerpo", "especialidad", "departamento");
    private final ProfesorRepository repository;
    private final long tamanoMaximo;

    public ProfesorImportacionService(ProfesorRepository repository,
                                      @Value("${spring.servlet.multipart.max-file-size:1MB}") String tamanoMaximo) {
        this.repository = repository;
        this.tamanoMaximo = DataSize.parse(tamanoMaximo).toBytes();
    }

    @Transactional
    public ImportacionProfesoresDto importar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Adjunta un archivo XML que contenga profesores.");
        }
        if (tamanoMaximo >= 0 && archivo.getSize() > tamanoMaximo) {
            throw new MaxUploadSizeExceededException(tamanoMaximo);
        }
        List<Profesor> profesores = leerProfesores(archivo);
        Set<String> dniEncontrados = new HashSet<>();
        for (int i = 0; i < profesores.size(); i++) {
            String dni = profesores.get(i).getDni();
            if (!dniEncontrados.add(dni.toUpperCase(Locale.ROOT))) {
                throw new ReglaNegocioException("Profesor " + (i + 1) + ": el DNI está repetido dentro del XML.");
            }
            if (repository.existsByDniIgnoreCase(dni)) {
                throw new ReglaNegocioException("Profesor " + (i + 1) + ": el DNI ya está registrado en la base de datos.");
            }
        }
        // Se comprueba todo el archivo antes de insertar. La transacción revierte cualquier fallo al guardar.
        repository.saveAll(profesores);
        repository.flush();
        return new ImportacionProfesoresDto(profesores.size());
    }

    private List<Profesor> leerProfesores(MultipartFile archivo) {
        try (var entrada = archivo.getInputStream()) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
            // El XML de profesores no necesita DTD, entidades externas ni acceso a ficheros o direcciones externas.
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            var lector = factory.newDocumentBuilder();
            lector.setErrorHandler(new DefaultHandler() {
                @Override
                public void error(SAXParseException ex) throws SAXException {
                    throw ex;
                }

                @Override
                public void fatalError(SAXParseException ex) throws SAXException {
                    throw ex;
                }
            });
            Element raiz = lector.parse(entrada).getDocumentElement();
            if (!"profesores".equals(raiz.getTagName()) || raiz.hasAttributes()) {
                throw new IllegalArgumentException("La raíz del XML debe ser <profesores>, sin atributos.");
            }
            List<Element> elementos = hijos(raiz);
            if (elementos.isEmpty()) {
                throw new IllegalArgumentException("El XML debe contener al menos un <profesor>.");
            }
            List<Profesor> profesores = new ArrayList<>();
            for (int i = 0; i < elementos.size(); i++) {
                profesores.add(leerProfesor(elementos.get(i), i + 1));
            }
            return profesores;
        } catch (SAXParseException ex) {
            throw new IllegalArgumentException("XML no válido en la línea " + ex.getLineNumber()
                    + ". Comprueba las etiquetas; no se admiten declaraciones DOCTYPE.");
        } catch (SAXException ex) {
            throw new IllegalArgumentException("El archivo no contiene un XML de profesores válido.");
        } catch (IOException ex) {
            throw new IllegalArgumentException("No se ha podido leer el archivo XML.");
        } catch (ParserConfigurationException ex) {
            throw new IllegalStateException("No se ha podido preparar el lector XML.", ex);
        }
    }

    private Profesor leerProfesor(Element elemento, int posicion) {
        if (!"profesor".equals(elemento.getTagName()) || elemento.hasAttributes()) {
            throw new IllegalArgumentException("Profesor " + posicion + ": se esperaba <profesor>, sin atributos.");
        }
        Map<String, String> datos = new HashMap<>();
        for (Element campo : hijos(elemento)) {
            String nombre = campo.getTagName();
            if (!CAMPOS.contains(nombre) || campo.hasAttributes()) {
                throw new IllegalArgumentException("Profesor " + posicion + ": campo no admitido: " + nombre + ".");
            }
            for (Node nodo = campo.getFirstChild(); nodo != null; nodo = nodo.getNextSibling()) {
                if (nodo.getNodeType() != Node.TEXT_NODE && nodo.getNodeType() != Node.CDATA_SECTION_NODE
                        && nodo.getNodeType() != Node.COMMENT_NODE) {
                    throw new IllegalArgumentException("Profesor " + posicion + ": " + nombre + " debe contener solo texto.");
                }
            }
            if (datos.putIfAbsent(nombre, campo.getTextContent().trim()) != null) {
                throw new IllegalArgumentException("Profesor " + posicion + ": campo repetido: " + nombre + ".");
            }
        }
        Profesor profesor = new Profesor();
        profesor.setNombre(campo(datos, "nombre", 80, posicion));
        profesor.setApellidos(campo(datos, "apellidos", 100, posicion));
        profesor.setDni(campo(datos, "dni", 20, posicion));
        profesor.setCp(campo(datos, "cp", 10, posicion));
        profesor.setLocalidad(campo(datos, "localidad", 100, posicion));
        profesor.setTelefono(campo(datos, "telefono", 20, posicion));
        profesor.setDireccion(campo(datos, "direccion", 160, posicion));
        profesor.setCuerpo(campo(datos, "cuerpo", 80, posicion));
        profesor.setEspecialidad(campo(datos, "especialidad", 100, posicion));
        profesor.setDepartamento(campo(datos, "departamento", 100, posicion));
        return profesor;
    }

    private String campo(Map<String, String> datos, String nombre, int longitudMaxima, int posicion) {
        String valor = datos.get(nombre);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Profesor " + posicion + ": falta el campo obligatorio " + nombre + ".");
        }
        if (valor.length() > longitudMaxima) {
            throw new IllegalArgumentException("Profesor " + posicion + ": " + nombre
                    + " no puede superar " + longitudMaxima + " caracteres.");
        }
        return valor;
    }

    private List<Element> hijos(Element padre) {
        List<Element> elementos = new ArrayList<>();
        for (Node nodo = padre.getFirstChild(); nodo != null; nodo = nodo.getNextSibling()) {
            if (nodo instanceof Element elemento) {
                elementos.add(elemento);
            } else if (nodo.getNodeType() != Node.COMMENT_NODE && !nodo.getTextContent().isBlank()) {
                throw new IllegalArgumentException("No se admite texto fuera de los campos del profesor.");
            }
        }
        return elementos;
    }
}
