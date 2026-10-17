import bpy
import math
import os

OUTPUT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "android", "assets", "sprites"))
STORE_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "store_assets"))
os.makedirs(OUTPUT_DIR, exist_ok=True)
os.makedirs(STORE_DIR, exist_ok=True)

def clear_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)

def make_material(name, rgba, roughness=0.55, metallic=0.0, emission_rgba=None, emission_strength=0.0):
    mat = bpy.data.materials.new(name=name)
    mat.use_nodes = True
    bsdf = mat.node_tree.nodes.get("Principled BSDF")
    if bsdf:
        bsdf.inputs["Base Color"].default_value = rgba
        bsdf.inputs["Roughness"].default_value = roughness
        bsdf.inputs["Metallic"].default_value = metallic
        if emission_rgba and "Emission Color" in bsdf.inputs:
            bsdf.inputs["Emission Color"].default_value = emission_rgba
            bsdf.inputs["Emission Strength"].default_value = emission_strength
    return mat

def setup_camera_and_lights(ortho_scale=3.4, iso_angle_deg=32.0):
    scene = bpy.context.scene
    # Use EEVEE for fast, clean stylized renders
    for eng in ["BLENDER_EEVEE_NEXT", "BLENDER_EEVEE", "CYCLES"]:
        try:
            scene.render.engine = eng
            break
        except Exception:
            continue
    scene.render.film_transparent = True
    try:
        scene.view_settings.view_transform = 'Standard'
        scene.view_settings.look = 'Medium High Contrast'
    except Exception:
        pass
    scene.render.image_settings.file_format = 'PNG'
    scene.render.image_settings.color_mode = 'RGBA'
    scene.render.resolution_x = 256
    scene.render.resolution_y = 256

    # Camera
    cam_data = bpy.data.cameras.new("OrthoCam")
    cam_data.type = 'ORTHO'
    cam_data.ortho_scale = ortho_scale
    cam_obj = bpy.data.objects.new("OrthoCam", cam_data)
    scene.collection.objects.link(cam_obj)
    scene.camera = cam_obj

    rad = math.radians(iso_angle_deg)
    dist = 8.0
    cam_obj.location = (0.0, -dist * math.sin(rad), dist * math.cos(rad))
    cam_obj.rotation_euler = (rad, 0.0, 0.0)

    # Key Sun Light
    sun_data = bpy.data.lights.new(name="KeySun", type='SUN')
    sun_data.energy = 2.0
    sun_data.color = (1.0, 0.97, 0.90)
    sun_obj = bpy.data.objects.new(name="KeySun", object_data=sun_data)
    scene.collection.objects.link(sun_obj)
    sun_obj.rotation_euler = (math.radians(38), math.radians(-28), math.radians(20))

    # Fill Light
    fill_data = bpy.data.lights.new(name="FillSun", type='SUN')
    fill_data.energy = 0.8
    fill_data.color = (0.75, 0.90, 1.0)
    fill_obj = bpy.data.objects.new(name="FillSun", object_data=fill_data)
    scene.collection.objects.link(fill_obj)
    fill_obj.rotation_euler = (math.radians(-30), math.radians(40), math.radians(-15))

def render_to(filename, res=256, out_dir=OUTPUT_DIR):
    scene = bpy.context.scene
    scene.render.resolution_x = res
    scene.render.resolution_y = res
    scene.render.filepath = os.path.join(out_dir, filename)
    bpy.ops.render.render(write_still=True)
    print(f"Rendered {scene.render.filepath}")

def build_spring_fountain():
    clear_scene()
    setup_camera_and_lights(ortho_scale=3.0, iso_angle_deg=25.0)
    stone_mat = make_material("Stone", (0.72, 0.77, 0.78, 1.0), roughness=0.7)
    moss_mat = make_material("Moss", (0.35, 0.74, 0.52, 1.0), roughness=0.6)
    water_mat = make_material("Water", (0.20, 0.82, 0.96, 1.0), roughness=0.15,
                              emission_rgba=(0.25, 0.85, 1.0, 1.0), emission_strength=1.4)

    # Outer stone basin
    bpy.ops.mesh.primitive_cylinder_add(vertices=10, radius=1.15, depth=0.45, location=(0, 0, 0.0))
    basin = bpy.context.active_object
    basin.data.materials.append(stone_mat)

    # Moss rim
    bpy.ops.mesh.primitive_torus_add(major_radius=0.98, minor_radius=0.18, major_segments=12, minor_segments=8, location=(0, 0, 0.22))
    rim = bpy.context.active_object
    rim.data.materials.append(moss_mat)

    # Glowing water pool
    bpy.ops.mesh.primitive_cylinder_add(vertices=16, radius=0.84, depth=0.48, location=(0, 0, 0.06))
    pool = bpy.context.active_object
    pool.data.materials.append(water_mat)

    # Center bubbling water crystal
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.38, location=(0, 0, 0.42))
    crystal = bpy.context.active_object
    crystal.data.materials.append(water_mat)

    render_to("spring_fountain.png")

def build_pine_tree(bloom=True):
    clear_scene()
    setup_camera_and_lights(ortho_scale=3.2, iso_angle_deg=35.0)
    trunk_mat = make_material("Trunk", (0.45, 0.30, 0.20, 1.0), roughness=0.8)
    if bloom:
        foliage_mat = make_material("PineBloom", (0.20, 0.78, 0.52, 1.0), roughness=0.45,
                                    emission_rgba=(0.15, 0.65, 0.45, 1.0), emission_strength=0.25)
        top_mat = make_material("PineTop", (0.40, 0.90, 0.62, 1.0), roughness=0.4)
    else:
        foliage_mat = make_material("PineDry", (0.62, 0.53, 0.40, 1.0), roughness=0.75)
        top_mat = make_material("PineDryTop", (0.70, 0.60, 0.46, 1.0), roughness=0.75)

    bpy.ops.mesh.primitive_cylinder_add(vertices=7, radius=0.22, depth=0.7, location=(0, 0, -0.55))
    trunk = bpy.context.active_object
    trunk.data.materials.append(trunk_mat)

    tiers = [
        (0.95, 0.9, -0.1, foliage_mat),
        (0.75, 0.85, 0.38, foliage_mat),
        (0.52, 0.75, 0.82, top_mat),
    ]
    for rad, depth, z, mat in tiers:
        bpy.ops.mesh.primitive_cone_add(vertices=7, radius1=rad, radius2=0.05, depth=depth, location=(0, 0, z))
        cone = bpy.context.active_object
        cone.rotation_euler = (0, 0, z * 0.6)
        cone.data.materials.append(mat)

    render_to("tree_pine_bloom.png" if bloom else "tree_pine_dormant.png")

def build_sakura_tree(bloom=True):
    clear_scene()
    setup_camera_and_lights(ortho_scale=3.3, iso_angle_deg=34.0)
    trunk_mat = make_material("SakuraTrunk", (0.38, 0.25, 0.24, 1.0), roughness=0.75)
    if bloom:
        canopy_mat = make_material("SakuraBloom", (0.98, 0.58, 0.76, 1.0), roughness=0.4,
                                   emission_rgba=(1.0, 0.65, 0.82, 1.0), emission_strength=0.35)
        accent_mat = make_material("SakuraLight", (1.0, 0.80, 0.90, 1.0), roughness=0.35)
    else:
        canopy_mat = make_material("SakuraDry", (0.64, 0.56, 0.52, 1.0), roughness=0.75)
        accent_mat = make_material("SakuraDry2", (0.70, 0.62, 0.57, 1.0), roughness=0.75)

    bpy.ops.mesh.primitive_cylinder_add(vertices=8, radius=0.20, depth=1.0, location=(0, 0, -0.45))
    trunk = bpy.context.active_object
    trunk.data.materials.append(trunk_mat)

    spheres = [
        ((0.0, 0.0, 0.35), 0.72 if bloom else 0.52, canopy_mat),
        ((-0.48, 0.18, 0.18), 0.50 if bloom else 0.36, accent_mat),
        ((0.48, -0.12, 0.22), 0.52 if bloom else 0.38, canopy_mat),
        ((0.12, 0.42, 0.55), 0.46 if bloom else 0.32, accent_mat),
    ]
    for loc, r, mat in spheres:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=r, location=loc)
        s = bpy.context.active_object
        s.data.materials.append(mat)

    render_to("tree_sakura_bloom.png" if bloom else "tree_sakura_dormant.png")

def build_lotus_flower(bloom=True):
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.9, iso_angle_deg=22.0)
    pad_mat = make_material("LilyPad", (0.24, 0.72, 0.48, 1.0) if bloom else (0.52, 0.50, 0.38, 1.0), roughness=0.55)
    petal_mat = make_material("Petal", (1.0, 0.62, 0.80, 1.0) if bloom else (0.68, 0.58, 0.54, 1.0), roughness=0.35,
                              emission_rgba=(1.0, 0.55, 0.78, 1.0) if bloom else None,
                              emission_strength=0.45 if bloom else 0.0)
    core_mat = make_material("Core", (1.0, 0.88, 0.28, 1.0), roughness=0.3,
                             emission_rgba=(1.0, 0.85, 0.25, 1.0), emission_strength=0.8 if bloom else 0.1)

    # Lily pad base
    bpy.ops.mesh.primitive_cylinder_add(vertices=12, radius=1.05, depth=0.14, location=(0, 0, -0.15))
    pad = bpy.context.active_object
    pad.data.materials.append(pad_mat)

    # Petals arranged in a ring
    num_petals = 8
    tilt = math.radians(52 if bloom else 18)
    dist = 0.46 if bloom else 0.22
    for i in range(num_petals):
        angle = (2 * math.pi * i) / num_petals
        x = math.cos(angle) * dist
        y = math.sin(angle) * dist
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.32, location=(x, y, 0.15))
        p = bpy.context.active_object
        p.scale = (0.65, 1.15, 0.42)
        p.rotation_euler = (tilt * math.sin(angle), -tilt * math.cos(angle), angle)
        p.data.materials.append(petal_mat)

    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.26, location=(0, 0, 0.24))
    core = bpy.context.active_object
    core.data.materials.append(core_mat)

    render_to("flower_lotus_bloom.png" if bloom else "flower_lotus_dormant.png")

def build_mushroom_cluster(bloom=True):
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.9, iso_angle_deg=32.0)
    stem_mat = make_material("Stem", (0.92, 0.90, 0.84, 1.0), roughness=0.6)
    if bloom:
        cap_mat = make_material("GlowCap", (0.28, 0.85, 0.95, 1.0), roughness=0.3,
                                emission_rgba=(0.20, 0.88, 1.0, 1.0), emission_strength=0.95)
    else:
        cap_mat = make_material("DryCap", (0.55, 0.52, 0.58, 1.0), roughness=0.75)

    mushrooms = [
        ((0.0, 0.0, 0.0), 0.62, 0.75),
        ((-0.52, -0.18, -0.15), 0.38, 0.50),
        ((0.48, 0.15, -0.10), 0.42, 0.55),
    ]
    for (x, y, z), rad, h in mushrooms:
        bpy.ops.mesh.primitive_cylinder_add(vertices=8, radius=rad * 0.32, depth=h, location=(x, y, z))
        stem = bpy.context.active_object
        stem.data.materials.append(stem_mat)

        bpy.ops.mesh.primitive_cone_add(vertices=10, radius1=rad, radius2=rad * 0.18, depth=rad * 0.75, location=(x, y, z + h * 0.55))
        cap = bpy.context.active_object
        cap.data.materials.append(cap_mat)

    render_to("mushroom_cluster_bloom.png" if bloom else "mushroom_cluster_dormant.png")

def build_crystal_spire(bloom=True):
    clear_scene()
    setup_camera_and_lights(ortho_scale=3.0, iso_angle_deg=30.0)
    if bloom:
        c_mat = make_material("CrystalGlow", (0.52, 0.38, 0.98, 1.0), roughness=0.15, metallic=0.2,
                              emission_rgba=(0.56, 0.45, 1.0, 1.0), emission_strength=1.1)
    else:
        c_mat = make_material("CrystalDormant", (0.50, 0.48, 0.56, 1.0), roughness=0.55)

    spires = [
        ((0.0, 0.0, 0.15), 0.42, 1.45, (0.0, 0.0, 0.2)),
        ((-0.45, -0.1, -0.05), 0.28, 0.95, (0.1, -0.22, 0.5)),
        ((0.42, 0.12, -0.05), 0.30, 1.05, (-0.12, 0.20, -0.4)),
    ]
    for loc, r, h, rot in spires:
        bpy.ops.mesh.primitive_cone_add(vertices=6, radius1=r, radius2=0.04, depth=h, location=loc)
        sp = bpy.context.active_object
        sp.rotation_euler = rot
        sp.data.materials.append(c_mat)

    render_to("crystal_spire_bloom.png" if bloom else "crystal_spire_dormant.png")

def build_decorative_rock():
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.8, iso_angle_deg=28.0)
    rock_mat = make_material("Rock", (0.64, 0.68, 0.72, 1.0), roughness=0.8)
    moss_mat = make_material("RockMoss", (0.34, 0.72, 0.48, 1.0), roughness=0.65)

    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.68, location=(-0.15, 0.0, 0.0))
    r1 = bpy.context.active_object
    r1.scale = (1.15, 0.9, 0.72)
    r1.data.materials.append(rock_mat)

    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.42, location=(0.45, -0.18, -0.12))
    r2 = bpy.context.active_object
    r2.data.materials.append(rock_mat)

    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.38, location=(-0.12, 0.08, 0.36))
    m = bpy.context.active_object
    m.scale = (1.1, 0.85, 0.35)
    m.data.materials.append(moss_mat)

    render_to("decorative_rock.png")

def build_butterfly():
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.5, iso_angle_deg=15.0)
    wing_mat = make_material("Wing", (1.0, 0.76, 0.22, 1.0), roughness=0.3,
                             emission_rgba=(1.0, 0.80, 0.28, 1.0), emission_strength=0.6)
    body_mat = make_material("Body", (0.22, 0.18, 0.16, 1.0), roughness=0.6)

    bpy.ops.mesh.primitive_cylinder_add(vertices=8, radius=0.09, depth=0.85, location=(0, 0, 0))
    body = bpy.context.active_object
    body.rotation_euler = (math.radians(90), 0, 0)
    body.data.materials.append(body_mat)

    for sign in [-1, 1]:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.48, location=(sign * 0.42, 0.15, 0.05))
        w1 = bpy.context.active_object
        w1.scale = (1.1, 0.75, 0.15)
        w1.rotation_euler = (0, sign * math.radians(-18), sign * math.radians(15))
        w1.data.materials.append(wing_mat)

        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.34, location=(sign * 0.34, -0.28, 0.02))
        w2 = bpy.context.active_object
        w2.scale = (0.95, 0.75, 0.15)
        w2.rotation_euler = (0, sign * math.radians(-15), sign * math.radians(-15))
        w2.data.materials.append(wing_mat)

    render_to("creature_butterfly.png")

def build_app_icon():
    clear_scene()
    scene = bpy.context.scene
    setup_camera_and_lights(ortho_scale=4.2, iso_angle_deg=22.0)
    scene.render.film_transparent = False
    world = bpy.data.worlds.new("IconWorld")
    scene.world = world
    world.use_nodes = True
    bg = world.node_tree.nodes.get("Background")
    if bg:
        bg.inputs[0].default_value = (0.07, 0.18, 0.15, 1.0)

    island_mat = make_material("IslandBase", (0.20, 0.56, 0.42, 1.0), roughness=0.55)
    ring_mat = make_material("RingStone", (0.85, 0.82, 0.74, 1.0), roughness=0.6)
    water_mat = make_material("GlowWater", (0.18, 0.85, 0.98, 1.0), roughness=0.15,
                              emission_rgba=(0.22, 0.88, 1.0, 1.0), emission_strength=1.5)
    petal_mat = make_material("IconFlower", (1.0, 0.58, 0.78, 1.0), roughness=0.3,
                              emission_rgba=(1.0, 0.62, 0.82, 1.0), emission_strength=0.65)

    # Island disc
    bpy.ops.mesh.primitive_cylinder_add(vertices=24, radius=1.85, depth=0.4, location=(0, 0, -0.25))
    disc = bpy.context.active_object
    disc.data.materials.append(island_mat)

    # Outer & inner concentric rings
    for r in [1.45, 0.95]:
        bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=0.14, major_segments=24, minor_segments=10, location=(0, 0, 0.02))
        t = bpy.context.active_object
        t.data.materials.append(ring_mat)

    # Glowing water channels
    for angle_deg in [0, 90, 180, 270]:
        a = math.radians(angle_deg)
        bpy.ops.mesh.primitive_cube_add(size=0.22, location=(math.cos(a) * 0.95, math.sin(a) * 0.95, 0.14))
        c = bpy.context.active_object
        c.scale = (3.2 if angle_deg in [0, 180] else 0.65, 3.2 if angle_deg in [90, 270] else 0.65, 0.45)
        c.data.materials.append(water_mat)

    # Center glowing water spring + blooming flower
    bpy.ops.mesh.primitive_cylinder_add(vertices=16, radius=0.52, depth=0.35, location=(0, 0, 0.12))
    pool = bpy.context.active_object
    pool.data.materials.append(water_mat)

    for i in range(6):
        a = (2 * math.pi * i) / 6
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.28, location=(math.cos(a) * 0.32, math.sin(a) * 0.32, 0.38))
        p = bpy.context.active_object
        p.data.materials.append(petal_mat)

    render_to("app_icon_512.png", res=512, out_dir=STORE_DIR)

if __name__ == "__main__":
    build_spring_fountain()
    build_pine_tree(bloom=False)
    build_pine_tree(bloom=True)
    build_sakura_tree(bloom=False)
    build_sakura_tree(bloom=True)
    build_lotus_flower(bloom=False)
    build_lotus_flower(bloom=True)
    build_mushroom_cluster(bloom=False)
    build_mushroom_cluster(bloom=True)
    build_crystal_spire(bloom=False)
    build_crystal_spire(bloom=True)
    build_decorative_rock()
    build_butterfly()
    build_app_icon()
    print("All Blender 3D sprites and app icon rendered successfully!")
