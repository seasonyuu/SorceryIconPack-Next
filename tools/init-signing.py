"""Create a private, one-time signing configuration for Sorcery Icons Next."""
import hashlib
import os
from pathlib import Path
import secrets
import subprocess


def main():
    os.umask(0o077)
    root = Path(__file__).resolve().parents[1]
    directory = Path(os.getenv("SORCERY_SIGNING_DIR") or
                     Path.home() / ".config/sorcery-icons-next/signing")
    if not directory.is_absolute():
        raise SystemExit("SORCERY_SIGNING_DIR 必须是绝对路径")
    directory = directory.resolve()
    if root == directory or root in directory.parents:
        raise SystemExit("签名目录必须位于项目之外")
    try:
        directory.mkdir(mode=0o700, parents=True)
    except FileExistsError:
        raise SystemExit(f"目录已存在，拒绝覆盖，请检查原有签名配置 {directory}")

    alias = "sorcery-next"
    password = secrets.token_hex(32)
    properties = directory / "signing.properties"
    # Keep the recovery information even if keytool is interrupted.
    with properties.open("x", encoding="ascii") as config:
        config.write(f"KEY_ALIAS={alias}\nSTORE_PASSWORD={password}\nKEY_PASSWORD={password}\n")
    common = ["-keystore", str(directory / "release.p12"), "-storetype", "PKCS12",
              "-alias", alias, "-storepass:env", "SORCERY_KEYTOOL_PASSWORD"]
    env = dict(os.environ, SORCERY_KEYTOOL_PASSWORD=password)
    subprocess.run(["keytool", "-genkeypair", *common, "-keyalg", "RSA",
                    "-keysize", "4096", "-validity", "36500", "-dname",
                    "CN=Sorcery Icons Next", "-noprompt"], env=env, check=True)
    cert = subprocess.check_output(["keytool", "-exportcert", *common], env=env)
    digest = hashlib.sha256(cert).hexdigest()
    with properties.open("a", encoding="ascii") as config:
        config.write(f"CERT_SHA256={digest}\n")
    print(f"签名目录 {directory}\nCERT_SHA256={digest}")
    print("请加密备份 release.p12 和含明文密码的 signing.properties，勿提交或分享。")


if __name__ == "__main__":
    main()
