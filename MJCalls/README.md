# MJ Calls

MJ Calls uses the complete **Rill Phone** Android dialer/contact-manager codebase from [Goodwy/RPhone](https://github.com/Goodwy/RPhone) as a Git submodule at `RPhone/`.

- Upstream source revision: `151005f0b42c44277888cd557d13319025b15afd`
- Upstream license: **GNU GPL-3.0**. The upstream `LICENSE`, copyright notices, and `CNAP_COPYRIGHT.md` remain in `RPhone/`.
- The GitHub Actions build applies the MJ Calls application ID, display name, and MJ emerald/white handset launcher icon before producing a **debug APK**.
- Android minimum supported version: **Android 10 (API 29)**, as required by the upstream project.
- Package name in the branded APK: `com.mj.calls`.

Clone the parent repository with submodules:

```bash
git clone --recurse-submodules https://github.com/manibharathi1984/FileManager.git
```

To initialize the upstream source after a normal clone:

```bash
git submodule update --init --recursive
```

Upstream project and original authorship remain credited to Goodwy and the upstream contributors. This MJ Calls integration is not an official Goodwy release.
