"""Compile and link the actual ES 3 shaders on a surfaceless Mesa host."""
import ctypes as c
import os
from pathlib import Path
import re
import sys
import time

os.environ.setdefault("EGL_PLATFORM", "surfaceless")
egl = c.CDLL("libEGL.so.1")
gl = c.CDLL("libGL.so.1")
ptr = c.c_void_p
egl.eglGetDisplay.restype = egl.eglCreateContext.restype = ptr
display = ptr(egl.eglGetDisplay(None))
if not egl.eglInitialize(display, None, None):
    raise RuntimeError("Cannot initialize EGL")
# EGL_KHR_no_config_context, OpenGL ES 3
context = ptr(egl.eglCreateContext(display, None, None, (c.c_int * 3)(0x3098, 3, 0x3038)))
if not context or not egl.eglMakeCurrent(display, None, None, context):
    raise RuntimeError("Cannot create surfaceless ES context")
gl.glGetString.restype = c.c_char_p
print(gl.glGetString(0x1f01), gl.glGetString(0x1f02))
source = Path(sys.argv[1] if len(sys.argv) > 1 else
              "app/src/main/java/com/example/gl/FortnoxShaders.kt").read_text()
parts = dict(re.findall(r'const val (\w+) = """(.*?)"""', source, re.S))
order = source.split("val COMPOSITE_GRAIN_FRAG: String = listOf(")[1].split(")")[0]
parts["COMPOSITE_GRAIN_FRAG"] = "".join(parts[key.strip()] for key in order.split(","))
full = parts["COMPOSITE_GRAIN_FRAG"]
start = full.index("#ifdef LEGACY_DYES")
end = full.index("#endif", start) + len("#endif")
parts["STANDARD_FRAG"] = (full[:start] + full[end:]).replace("#define LEGACY_DYES", "")


def check(handle, query, log, flag):
    result = c.c_int()
    query(handle, flag, c.byref(result))
    if not result.value:
        buf = c.create_string_buffer(16384)
        log(handle, len(buf), None, buf)
        raise RuntimeError(buf.value.decode())


def compile_shader(kind, text):
    shader = gl.glCreateShader(kind)
    gl.glShaderSource(shader, 1, c.byref(c.c_char_p(text.encode())), None)
    gl.glCompileShader(shader)
    check(shader, gl.glGetShaderiv, gl.glGetShaderInfoLog, 0x8b81)
    return shader


vertex = compile_shader(0x8b31, parts["VERTEX_SHADER"])
for name, code in parts.items():
    if not name.endswith("_FRAG"):
        continue
    start = time.monotonic()
    fragment = compile_shader(0x8b30, code)
    program = gl.glCreateProgram()
    gl.glAttachShader(program, vertex)
    gl.glAttachShader(program, fragment)
    gl.glLinkProgram(program)
    check(program, gl.glGetProgramiv, gl.glGetProgramInfoLog, 0x8b82)
    print(name, round((time.monotonic() - start) * 1000, 2), "ms")
    gl.glDeleteProgram(program)
    gl.glDeleteShader(fragment)
gl.glDeleteShader(vertex)
egl.eglMakeCurrent(display, None, None, None)
egl.eglDestroyContext(display, context)
egl.eglTerminate(display)
