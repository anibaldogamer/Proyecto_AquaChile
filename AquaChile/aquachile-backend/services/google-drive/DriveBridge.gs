/**
 * Puente privado entre AquaChile y el Drive de la cuenta que publica este script.
 * Configurar BRIDGE_SECRET en Configuración del proyecto > Propiedades del script.
 */
const ROOT_FOLDER_NAME = 'AquaChile_Curriculums';
const SECRET_PROPERTY_NAME = 'BRIDGE_SECRET';

function doPost(event) {
  try {
    const request = JSON.parse(event && event.postData ? event.postData.contents : '{}');
    const configuredSecret = PropertiesService.getScriptProperties()
      .getProperty(SECRET_PROPERTY_NAME);

    if (!configuredSecret || !constantTimeEquals_(request.secret || '', configuredSecret)) {
      return json_({ ok: false, message: 'Solicitud no autorizada.' });
    }

    if (request.action === 'upload') {
      return uploadCv_(request);
    }
    if (request.action === 'download') {
      return downloadCv_(request);
    }
    return json_({ ok: false, message: 'Acción no reconocida.' });
  } catch (error) {
    return json_({ ok: false, message: 'No se pudo procesar la solicitud.' });
  }
}

function uploadCv_(request) {
  const area = request.area === 'candidatos' ? 'candidatos' : 'postulaciones';
  const id = String(request.id || '').replace(/[^0-9]/g, '');
  const personName = normalizeName_(request.name || 'postulante');
  const fileName = String(request.fileName || '').replace(/[\\/]/g, '_');
  const mimeType = String(request.mimeType || '');
  const base64 = String(request.base64 || '');

  if (!id || !fileName || !base64) {
    return json_({ ok: false, message: 'Faltan datos del CV.' });
  }
  if (mimeType !== 'application/pdf'
      && mimeType !== 'application/vnd.openxmlformats-officedocument.wordprocessingml.document') {
    return json_({ ok: false, message: 'Solo se aceptan archivos PDF o DOCX.' });
  }

  const root = getOrCreateFolder_(DriveApp.getRootFolder(), ROOT_FOLDER_NAME);
  const areaFolder = getOrCreateFolder_(root, area);
  const personFolder = getOrCreateFolder_(areaFolder, id + '_' + personName);
  const bytes = Utilities.base64Decode(base64);
  const blob = Utilities.newBlob(bytes, mimeType, fileName);
  const file = personFolder.createFile(blob);

  return json_({
    ok: true,
    fileId: file.getId(),
    fileName: file.getName(),
    mimeType: mimeType
  });
}

function downloadCv_(request) {
  const fileId = String(request.fileId || '');
  if (!/^[a-zA-Z0-9_-]+$/.test(fileId)) {
    return json_({ ok: false, message: 'Identificador de archivo inválido.' });
  }

  const file = DriveApp.getFileById(fileId);
  const blob = file.getBlob();
  return json_({
    ok: true,
    fileName: file.getName(),
    mimeType: blob.getContentType(),
    base64: Utilities.base64Encode(blob.getBytes())
  });
}

function getOrCreateFolder_(parent, name) {
  const folders = parent.getFoldersByName(name);
  return folders.hasNext() ? folders.next() : parent.createFolder(name);
}

function normalizeName_(value) {
  return String(value)
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '') || 'postulante';
}

function constantTimeEquals_(provided, expected) {
  if (typeof provided !== 'string' || typeof expected !== 'string') return false;
  let difference = provided.length ^ expected.length;
  const length = Math.max(provided.length, expected.length);
  for (let i = 0; i < length; i++) {
    difference |= (provided.charCodeAt(i) || 0) ^ (expected.charCodeAt(i) || 0);
  }
  return difference === 0;
}

function json_(value) {
  return ContentService.createTextOutput(JSON.stringify(value))
    .setMimeType(ContentService.MimeType.JSON);
}
