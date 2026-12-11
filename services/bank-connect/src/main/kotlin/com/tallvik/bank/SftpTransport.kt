package com.tallvik.bank

import com.typesafe.config.Config
import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.sftp.SFTPClient
import net.schmizz.sshj.transport.kex.Curve25519SHA256
import net.schmizz.sshj.transport.kex.DHGroups
import net.schmizz.sshj.transport.kex.ECDHNistP
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * One SFTP session to a bank's file gateway. The bank runs the server and publishes
 * the host key; we connect as a client with the user and key the bank enrolled.
 */
class SftpTransport(private val config: Config) {

    private fun sshConfig(): DefaultConfig {
        val ssh = DefaultConfig()
        ssh.keyExchangeFactories = listOf(
            Curve25519SHA256.Factory(),
            ECDHNistP.Factory256(),
            DHGroups.Group14SHA256(),
        )
        return ssh
    }

    private fun <T> withSession(bank: String, block: (SFTPClient, Config) -> T): T {
        val bankConfig = config.getConfig("banks.$bank")
        val client = SSHClient(sshConfig())
        client.connectTimeout = TimeUnit.SECONDS.toMillis(config.getLong("ssh.connectTimeoutSeconds")).toInt()
        client.addHostKeyVerifier(bankConfig.getString("hostKeyFingerprint"))
        client.connect(bankConfig.getString("host"), bankConfig.getInt("port"))
        try {
            if (bankConfig.hasPath("privateKeyPath")) {
                client.authPublickey(bankConfig.getString("username"), bankConfig.getString("privateKeyPath"))
            } else {
                client.authPassword(bankConfig.getString("username"), bankConfig.getString("password"))
            }
            return client.newSFTPClient().use { block(it, bankConfig) }
        } finally {
            client.disconnect()
        }
    }

    fun upload(bank: String, fileName: String, content: ByteArray) {
        withSession(bank) { sftp, bankConfig ->
            val temp = "${bankConfig.getString("outbox")}/.$fileName.part"
            sftp.open(temp, setOf(net.schmizz.sshj.sftp.OpenMode.WRITE, net.schmizz.sshj.sftp.OpenMode.CREAT)).use {
                it.write(0, content, 0, content.size)
            }
            sftp.rename(temp, "${bankConfig.getString("outbox")}/$fileName")
        }
    }

    fun downloadAll(bank: String): Map<String, ByteArray> =
        withSession(bank) { sftp, bankConfig ->
            val inbox = bankConfig.getString("inbox")
            sftp.ls(inbox).filter { it.isRegularFile }.associate { entry ->
                val out = ByteArrayOutputStream()
                sftp.open(entry.path).use { file ->
                    file.RemoteFileInputStream().use { it.copyTo(out) }
                }
                entry.name to out.toByteArray()
            }
        }
}
