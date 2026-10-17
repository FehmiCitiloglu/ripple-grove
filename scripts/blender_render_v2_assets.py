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

def setup_camera_and_lights(ortho_scale=3.4, iso_angle_deg=30.0):
    scene = bpy.context.scene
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

    # Warm Golden Key Light
    sun_data = bpy.data.lights.new(name="KeySun", type='SUN')
    sun_data.energy = 2.2
    sun_data.color = (1.0, 0.96, 0.88)
    sun_obj = bpy.data.objects.new(name="KeySun", object_data=sun_data)
    scene.collection.objects.link(sun_obj)
    sun_obj.rotation_euler = (math.radians(38), math.radians(-28), math.radians(20))

    # Cool Sky Fill Light
    fill_data = bpy.data.lights.new(name="FillSun", type='SUN')
    fill_data.energy = 0.95
    fill_data.color = (0.72, 0.92, 1.0)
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

def build_island_base_diorama():
    """Sculpted 3D floating miniature island cliff with rocky underside and mossy rim."""
    clear_scene()
    setup_camera_and_lights(ortho_scale=4.2, iso_angle_deg=26.0)
    cliff_dark = make_material("CliffDark", (0.34, 0.28, 0.24, 1.0), roughness=0.85)
    cliff_warm = make_material("CliffWarm", (0.54, 0.44, 0.35, 1.0), roughness=0.78)
    sand_rim = make_material("SandRim", (0.86, 0.77, 0.61, 1.0), roughness=0.65)
    grass_top = make_material("GrassTop", (0.34, 0.75, 0.53, 1.0), roughness=0.55)

    # Lower tapered floating rock cone
    bpy.ops.mesh.primitive_cone_add(vertices=14, radius1=1.82, radius2=0.65, depth=1.15, location=(0, 0, -0.58))
    cone = bpy.context.active_object
    cone.rotation_euler = (math.radians(180), 0, 0.2)
    cone.data.materials.append(cliff_dark)

    # Mid cliff rocky facets
    for i in range(10):
        ang = (2 * math.pi * i) / 10
        rx = math.cos(ang) * 1.55
        ry = math.sin(ang) * 1.55
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.48, location=(rx, ry, -0.25))
        rock = bpy.context.active_object
        rock.scale = (1.1, 1.1, 0.72)
        rock.data.materials.append(cliff_warm)

    # Warm sand collar
    bpy.ops.mesh.primitive_cylinder_add(vertices=28, radius=1.88, depth=0.22, location=(0, 0, -0.04))
    sand = bpy.context.active_object
    sand.data.materials.append(sand_rim)

    # Lush grass crown
    bpy.ops.mesh.primitive_cylinder_add(vertices=32, radius=1.80, depth=0.18, location=(0, 0, 0.08))
    top = bpy.context.active_object
    top.data.materials.append(grass_top)

    render_to("island_base_diorama.png", res=384)

def build_grass_tuft():
    """Stylized 3D lush grass blades and tiny cream wildflowers for ring/island decoration."""
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.2, iso_angle_deg=28.0)
    grass_mat = make_material("Blade", (0.34, 0.78, 0.52, 1.0), roughness=0.45)
    light_grass = make_material("LightBlade", (0.52, 0.88, 0.60, 1.0), roughness=0.4)
    flower_mat = make_material("CloverFlower", (1.0, 0.95, 0.82, 1.0), roughness=0.35,
                               emission_rgba=(1.0, 0.92, 0.70, 1.0), emission_strength=0.25)

    blades = [
        ((0.0, 0.0, 0.1), 0.22, 0.75, (0.1, 0.0, 0.0), grass_mat),
        ((-0.26, 0.08, 0.05), 0.18, 0.62, (0.15, -0.28, 0.3), light_grass),
        ((0.26, -0.05, 0.05), 0.19, 0.65, (-0.12, 0.26, -0.2), grass_mat),
        ((0.08, 0.24, 0.02), 0.16, 0.55, (0.25, 0.12, 0.5), light_grass),
        ((-0.12, -0.22, 0.02), 0.17, 0.52, (-0.22, -0.15, -0.4), grass_mat),
    ]
    for loc, r, h, rot, mat in blades:
        bpy.ops.mesh.primitive_cone_add(vertices=6, radius1=r, radius2=0.02, depth=h, location=loc)
        b = bpy.context.active_object
        b.rotation_euler = rot
        b.data.materials.append(mat)

    for floc in [(-0.18, -0.08, 0.36), (0.20, 0.12, 0.32)]:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.12, location=floc)
        f = bpy.context.active_object
        f.data.materials.append(flower_mat)

    render_to("grass_tuft.png", res=128)

def build_flower_bush():
    """Cozy wildflower bush with golden and lavender blossoms."""
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.5, iso_angle_deg=28.0)
    bush_mat = make_material("Bush", (0.28, 0.70, 0.46, 1.0), roughness=0.5)
    gold_mat = make_material("GoldBloom", (1.0, 0.84, 0.42, 1.0), roughness=0.3,
                             emission_rgba=(1.0, 0.82, 0.38, 1.0), emission_strength=0.35)
    lav_mat = make_material("LavBloom", (0.76, 0.64, 0.96, 1.0), roughness=0.3,
                            emission_rgba=(0.74, 0.62, 0.95, 1.0), emission_strength=0.3)

    for loc, r in [((0, 0, 0.05), 0.58), ((-0.36, -0.1, -0.05), 0.42), ((0.36, 0.08, -0.04), 0.44)]:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=r, location=loc)
        s = bpy.context.active_object
        s.scale = (1.1, 1.0, 0.78)
        s.data.materials.append(bush_mat)

    for idx, floc in enumerate([(-0.22, -0.25, 0.35), (0.18, -0.22, 0.38), (0.0, 0.15, 0.48), (-0.38, 0.08, 0.25), (0.35, 0.12, 0.26)]):
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.15, location=floc)
        fl = bpy.context.active_object
        fl.data.materials.append(gold_mat if idx % 2 == 0 else lav_mat)

    render_to("flower_bush.png", res=128)

def build_cloud_puff():
    """Soft stylized cream-white floating cloud for Main Menu and World Biomes."""
    clear_scene()
    setup_camera_and_lights(ortho_scale=3.4, iso_angle_deg=18.0)
    cloud_mat = make_material("CloudCream", (1.0, 0.98, 0.92, 1.0), roughness=0.4,
                              emission_rgba=(0.98, 0.96, 0.90, 1.0), emission_strength=0.4)

    puffs = [
        ((0.0, 0.0, 0.12), 0.68),
        ((-0.62, -0.05, 0.0), 0.50),
        ((0.62, -0.04, 0.02), 0.52),
        ((-0.98, -0.10, -0.08), 0.34),
        ((0.96, -0.10, -0.08), 0.36),
    ]
    for loc, r in puffs:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=r, location=loc)
        p = bpy.context.active_object
        p.scale = (1.15, 0.85, 0.78)
        p.data.materials.append(cloud_mat)

    render_to("cloud_puff.png", res=192)

def build_hand_cursor():
    """Stylized 3D pointing hand token for interactive Level 1 tutorial."""
    clear_scene()
    setup_camera_and_lights(ortho_scale=2.4, iso_angle_deg=12.0)
    hand_mat = make_material("HandCream", (1.0, 0.95, 0.84, 1.0), roughness=0.35,
                             emission_rgba=(1.0, 0.92, 0.75, 1.0), emission_strength=0.55)
    cuff_mat = make_material("CuffGold", (1.0, 0.82, 0.42, 1.0), roughness=0.3, metallic=0.2)

    # Palm
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=0.42, location=(0.0, -0.12, 0.0))
    palm = bpy.context.active_object
    palm.scale = (0.95, 1.05, 0.55)
    palm.data.materials.append(hand_mat)

    # Pointing index finger
    bpy.ops.mesh.primitive_cylinder_add(vertices=12, radius=0.15, depth=0.68, location=(-0.12, 0.36, 0.05))
    idx = bpy.context.active_object
    idx.rotation_euler = (math.radians(90), 0, 0)
    idx.data.materials.append(hand_mat)

    # Finger tip sphere
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=0.15, location=(-0.12, 0.68, 0.05))
    tip = bpy.context.active_object
    tip.data.materials.append(hand_mat)

    # Thumb
    bpy.ops.mesh.primitive_cylinder_add(vertices=10, radius=0.13, depth=0.38, location=(-0.42, -0.02, 0.0))
    thumb = bpy.context.active_object
    thumb.rotation_euler = (math.radians(90), 0, math.radians(-38))
    thumb.data.materials.append(hand_mat)

    # Golden wrist cuff
    bpy.ops.mesh.primitive_cylinder_add(vertices=14, radius=0.32, depth=0.18, location=(0.0, -0.56, 0.0))
    cuff = bpy.context.active_object
    cuff.rotation_euler = (math.radians(90), 0, 0)
    cuff.data.materials.append(cuff_mat)

    render_to("hand_cursor.png", res=128)

def build_ui_icons():
    """3D stylized UI icons: Petal, Filled Star, Empty Star, Hint Bulb, Lock."""
    # 1. Petal Icon
    clear_scene()
    setup_camera_and_lights(ortho_scale=1.9, iso_angle_deg=12.0)
    petal_mat = make_material("PetalIcon", (1.0, 0.64, 0.82, 1.0), roughness=0.28,
                              emission_rgba=(1.0, 0.68, 0.85, 1.0), emission_strength=0.55)
    gold_core = make_material("PetalCore", (1.0, 0.86, 0.40, 1.0), roughness=0.25,
                              emission_rgba=(1.0, 0.85, 0.40, 1.0), emission_strength=0.6)
    for i in range(5):
        a = (2 * math.pi * i) / 5 + math.pi / 2
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=0.36, location=(math.cos(a)*0.34, math.sin(a)*0.34, 0.0))
        p = bpy.context.active_object
        p.scale = (0.72, 1.1, 0.45)
        p.rotation_euler = (0, 0, a - math.pi / 2)
        p.data.materials.append(petal_mat)
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=0.24, location=(0, 0, 0.12))
    c = bpy.context.active_object
    c.data.materials.append(gold_core)
    render_to("icon_petal.png", res=96)

    # 2. Star Filled & Star Empty
    for filled in [True, False]:
        clear_scene()
        setup_camera_and_lights(ortho_scale=1.9, iso_angle_deg=10.0)
        star_mat = make_material(
            "StarMat",
            (1.0, 0.85, 0.36, 1.0) if filled else (0.32, 0.42, 0.38, 1.0),
            roughness=0.25 if filled else 0.7,
            metallic=0.2 if filled else 0.0,
            emission_rgba=(1.0, 0.84, 0.35, 1.0) if filled else None,
            emission_strength=0.65 if filled else 0.0
        )
        for i in range(5):
            a = (2 * math.pi * i) / 5 + math.pi / 2
            bpy.ops.mesh.primitive_cone_add(vertices=4, radius1=0.32, radius2=0.03, depth=0.68,
                                            location=(math.cos(a)*0.26, math.sin(a)*0.26, 0.0))
            ray = bpy.context.active_object
            ray.rotation_euler = (math.radians(-90), 0, a + math.pi / 2)
            ray.data.materials.append(star_mat)
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.32, location=(0, 0, 0.05))
        hub = bpy.context.active_object
        hub.data.materials.append(star_mat)
        render_to("icon_star_filled.png" if filled else "icon_star_empty.png", res=96)

    # 3. Hint Water-Drop / Lantern Icon
    clear_scene()
    setup_camera_and_lights(ortho_scale=1.9, iso_angle_deg=12.0)
    aqua_mat = make_material("HintAqua", (0.26, 0.86, 0.92, 1.0), roughness=0.2,
                             emission_rgba=(0.30, 0.90, 0.96, 1.0), emission_strength=0.75)
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=0.45, location=(0, -0.12, 0))
    drop = bpy.context.active_object
    drop.data.materials.append(aqua_mat)
    bpy.ops.mesh.primitive_cone_add(vertices=12, radius1=0.42, radius2=0.03, depth=0.65, location=(0, 0.24, 0))
    top = bpy.context.active_object
    top.rotation_euler = (math.radians(-90), 0, 0)
    top.data.materials.append(aqua_mat)
    render_to("icon_hint.png", res=96)

if __name__ == "__main__":
    build_island_base_diorama()
    build_grass_tuft()
    build_flower_bush()
    build_cloud_puff()
    build_hand_cursor()
    build_ui_icons()
    print("All Ripple Grove 2.0 additional Blender 3D diorama sprites rendered successfully!")
