//
//  PandoraAPITests.kt
//  pandoracore
//
//  Port of PandoraCoreTests/PandoraAPITests.swift — the endpoint and the
//  client-identity constants the whole protocol rests on.
//

package pandoracore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PandoraAPITests {

    @Test
    fun baseURLIsTheLegacyJSONRPCEndpoint() {
        assertEquals("https://tuner.pandora.com/services/json/", PandoraAPI.baseURL)
        assertTrue(PandoraAPI.baseURL.startsWith("https://"))
        assertTrue(PandoraAPI.baseURL.contains("tuner.pandora.com"))
    }

    @Test
    fun methodNamesMatchTheLegacyProtocol() {
        assertEquals("auth.partnerLogin", PandoraAPI.Method.partnerLogin)
        assertEquals("auth.userLogin", PandoraAPI.Method.userLogin)
    }

    @Test
    fun androidGenericClientConstantsMatchPithosReference() {
        // pithos/pandora/data.py, client_keys['android-generic']
        assertEquals("android", PandoraAPI.partnerUsername)
        assertEquals("AC7IBG09A3DTSYM4R41UJWL07VLN8JI7", PandoraAPI.partnerPassword)
        assertEquals("android-generic", PandoraAPI.partnerDeviceModel)
        assertEquals("5", PandoraAPI.version)
        assertEquals("6#26FRL\$ZWD", PandoraAPI.encryptKey)
        assertEquals("R=U!LH\$O2B#", PandoraAPI.decryptKey)
    }
}
