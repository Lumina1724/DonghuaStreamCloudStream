from pathlib import Path
root=Path(__file__).resolve().parent
expected=[
    root/'settings.gradle.kts', root/'build.gradle.kts',
    root/'.github/workflows/publicar.yml', root/'DonghuaStream/build.gradle.kts',
    root/'DonghuaStream/src/main/kotlin/com/edinson/donghuastream/DonghuaProvider.kt',
    root/'DonghuaStream/src/main/kotlin/com/edinson/donghuastream/DonghuaPlugin.kt',
]
for f in expected:
    assert f.is_file(),f'Archivo ausente: {f}'
print('Estructura OK; aun no demuestra compilacion ni reproduccion')

