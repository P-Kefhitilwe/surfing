Set-Location C:\Dev\SURFING\backend
$env:SURFING_DATA_DIR = "C:\Dev\SURFING\data"
$env:SURFING_ENGINE_EXE = "C:\Dev\SURFING\torrent-engine\cmake-build-msvc\Release\surfing_node.exe"
& "C:\Tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
