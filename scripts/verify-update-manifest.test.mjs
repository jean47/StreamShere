import test from 'node:test'
import assert from 'node:assert/strict'
import {
  expectedApkUrl,
  parseSums,
  sha256OfBuffer,
  verifyManifest
} from './verify-update-manifest.mjs'

const VERSION = '0.9.7'
const APK_SHA = sha256OfBuffer(Buffer.from('apk-de-test'))

function manifest(overrides = {}) {
  return {
    version: VERSION,
    versionCode: 20,
    apkUrl: expectedApkUrl(VERSION),
    notes: 'note',
    ...overrides
  }
}

test('un manifeste cohérent passe', () => {
  const { ok, errors } = verifyManifest({ manifest: manifest(), version: VERSION, versionCode: 20 })
  assert.equal(ok, true, errors.join(' / '))
})

test('une version différente est refusée', () => {
  const { ok, errors } = verifyManifest({ manifest: manifest({ version: '0.9.6' }), version: VERSION })
  assert.equal(ok, false)
  assert.match(errors.join(' '), /0\.9\.6/)
})

test('un versionCode différent est refusé', () => {
  const { ok } = verifyManifest({ manifest: manifest({ versionCode: 19 }), version: VERSION, versionCode: 20 })
  assert.equal(ok, false)
})

test('une apkUrl hors release est refusée', () => {
  const { ok, errors } = verifyManifest({
    manifest: manifest({ apkUrl: 'https://example.com/StreamShere-0.9.7.apk' }),
    version: VERSION
  })
  assert.equal(ok, false)
  assert.match(errors.join(' '), /apkUrl/)
})

test('un sha256 de manifeste faux est refusé', () => {
  const { ok } = verifyManifest({
    manifest: manifest({ sha256: '0'.repeat(64) }),
    version: VERSION,
    apkSha256: APK_SHA
  })
  assert.equal(ok, false)
})

test('un sha256 de manifeste exact est accepté', () => {
  const { ok, errors } = verifyManifest({
    manifest: manifest({ sha256: APK_SHA }),
    version: VERSION,
    apkSha256: APK_SHA
  })
  assert.equal(ok, true, errors.join(' / '))
})

test('un SHA256SUMS.txt qui ne correspond pas à l APK est refusé', () => {
  const { ok } = verifyManifest({
    manifest: manifest(),
    version: VERSION,
    apkSha256: APK_SHA,
    sums: '0'.repeat(64)
  })
  assert.equal(ok, false)
})

test('un SHA256SUMS.txt exact est accepté', () => {
  const { ok, errors } = verifyManifest({
    manifest: manifest(),
    version: VERSION,
    apkSha256: APK_SHA,
    sums: APK_SHA
  })
  assert.equal(ok, true, errors.join(' / '))
})

test('parseSums trouve la ligne de l APK et ignore les autres', () => {
  const texte = `${'1'.repeat(64)}  StreamShere-0.9.7.aab\n${'a'.repeat(64)}  StreamShere-0.9.7.apk\n`
  assert.equal(parseSums(texte, 'StreamShere-0.9.7.apk'), 'a'.repeat(64))
})

test('parseSums rend null quand l APK est absent', () => {
  assert.equal(parseSums(`${'1'.repeat(64)}  StreamShere-0.9.6.apk\n`, 'StreamShere-0.9.7.apk'), null)
  assert.equal(parseSums('', 'StreamShere-0.9.7.apk'), null)
})
