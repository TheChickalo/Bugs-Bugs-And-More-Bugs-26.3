package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
/**
 * Myrmid Worker - base (unclothed) model. GENERATED from the master Blockbench
 * project by tools/export.py; edit the .bbmodel / tools, then regenerate.
 *
 * Texture 64x64, box UV. Left limbs reuse the right limbs' UVs mirrored.
 * Rest pose = PartPose values below; animations ADD to xRot/yRot/zRot (resetPose()
 * in setupAnim restores the rest pose each frame).
 */
public class MyrmidWorkerModel extends EntityModel<MyrmidRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "myrmid_worker"), "main");

    /** Part-name path from the model root to every attachment point. */
    public static final Map<String, String[]> ATTACHMENT_PATHS = new HashMap<>();
    static {
        ATTACHMENT_PATHS.put("attach_head_top", new String[]{"root", "body", "mesosoma", "head", "head_accessories", "attach_head_top"});
        ATTACHMENT_PATHS.put("attach_face", new String[]{"root", "body", "mesosoma", "head", "head_accessories", "attach_face"});
        ATTACHMENT_PATHS.put("attach_gaster_top", new String[]{"root", "body", "mesosoma", "petiole", "gaster", "gaster_accessories", "attach_gaster_top"});
        ATTACHMENT_PATHS.put("right_hand_item", new String[]{"root", "body", "mesosoma", "right_manipulator_upper", "right_manipulator_lower", "right_hand_item"});
        ATTACHMENT_PATHS.put("left_hand_item", new String[]{"root", "body", "mesosoma", "left_manipulator_upper", "left_manipulator_lower", "left_hand_item"});
        ATTACHMENT_PATHS.put("attach_waist", new String[]{"root", "body", "mesosoma", "clothing", "attach_waist"});
        ATTACHMENT_PATHS.put("attach_back", new String[]{"root", "body", "mesosoma", "accessories", "attach_back"});
        ATTACHMENT_PATHS.put("attach_chest", new String[]{"root", "body", "mesosoma", "accessories", "attach_chest"});
    }

    public final ModelPart rootBone;
    public final ModelPart body;
    public final ModelPart mesosoma;
    public final ModelPart head;
    public final ModelPart rightAntennaBase;
    public final ModelPart rightAntennaTip;
    public final ModelPart leftAntennaBase;
    public final ModelPart leftAntennaTip;
    public final ModelPart rightMandible;
    public final ModelPart leftMandible;
    public final ModelPart headAccessories;
    public final ModelPart attachHeadTop;
    public final ModelPart attachFace;
    public final ModelPart petiole;
    public final ModelPart gaster;
    public final ModelPart gasterAccessories;
    public final ModelPart attachGasterTop;
    public final ModelPart rightManipulatorUpper;
    public final ModelPart rightManipulatorLower;
    public final ModelPart rightHandItem;
    public final ModelPart rightMiddleLegUpper;
    public final ModelPart rightMiddleLegLower;
    public final ModelPart rightHindLegUpper;
    public final ModelPart rightHindLegLower;
    public final ModelPart leftManipulatorUpper;
    public final ModelPart leftManipulatorLower;
    public final ModelPart leftHandItem;
    public final ModelPart leftMiddleLegUpper;
    public final ModelPart leftMiddleLegLower;
    public final ModelPart leftHindLegUpper;
    public final ModelPart leftHindLegLower;
    public final ModelPart clothing;
    public final ModelPart attachWaist;
    public final ModelPart accessories;
    public final ModelPart attachBack;
    public final ModelPart attachChest;
    /** Every bone by its Blockbench / animation name. */
    public final Map<String, ModelPart> partsByName = new HashMap<>();

    public MyrmidWorkerModel(ModelPart modelRoot) {
        super(modelRoot);
        this.rootBone = modelRoot.getChild("root");
        this.body = this.rootBone.getChild("body");
        this.mesosoma = this.body.getChild("mesosoma");
        this.head = this.mesosoma.getChild("head");
        this.rightAntennaBase = this.head.getChild("right_antenna_base");
        this.rightAntennaTip = this.rightAntennaBase.getChild("right_antenna_tip");
        this.leftAntennaBase = this.head.getChild("left_antenna_base");
        this.leftAntennaTip = this.leftAntennaBase.getChild("left_antenna_tip");
        this.rightMandible = this.head.getChild("right_mandible");
        this.leftMandible = this.head.getChild("left_mandible");
        this.headAccessories = this.head.getChild("head_accessories");
        this.attachHeadTop = this.headAccessories.getChild("attach_head_top");
        this.attachFace = this.headAccessories.getChild("attach_face");
        this.petiole = this.mesosoma.getChild("petiole");
        this.gaster = this.petiole.getChild("gaster");
        this.gasterAccessories = this.gaster.getChild("gaster_accessories");
        this.attachGasterTop = this.gasterAccessories.getChild("attach_gaster_top");
        this.rightManipulatorUpper = this.mesosoma.getChild("right_manipulator_upper");
        this.rightManipulatorLower = this.rightManipulatorUpper.getChild("right_manipulator_lower");
        this.rightHandItem = this.rightManipulatorLower.getChild("right_hand_item");
        this.rightMiddleLegUpper = this.mesosoma.getChild("right_middle_leg_upper");
        this.rightMiddleLegLower = this.rightMiddleLegUpper.getChild("right_middle_leg_lower");
        this.rightHindLegUpper = this.mesosoma.getChild("right_hind_leg_upper");
        this.rightHindLegLower = this.rightHindLegUpper.getChild("right_hind_leg_lower");
        this.leftManipulatorUpper = this.mesosoma.getChild("left_manipulator_upper");
        this.leftManipulatorLower = this.leftManipulatorUpper.getChild("left_manipulator_lower");
        this.leftHandItem = this.leftManipulatorLower.getChild("left_hand_item");
        this.leftMiddleLegUpper = this.mesosoma.getChild("left_middle_leg_upper");
        this.leftMiddleLegLower = this.leftMiddleLegUpper.getChild("left_middle_leg_lower");
        this.leftHindLegUpper = this.mesosoma.getChild("left_hind_leg_upper");
        this.leftHindLegLower = this.leftHindLegUpper.getChild("left_hind_leg_lower");
        this.clothing = this.mesosoma.getChild("clothing");
        this.attachWaist = this.clothing.getChild("attach_waist");
        this.accessories = this.mesosoma.getChild("accessories");
        this.attachBack = this.accessories.getChild("attach_back");
        this.attachChest = this.accessories.getChild("attach_chest");
        partsByName.put("root", this.rootBone);
        partsByName.put("body", this.body);
        partsByName.put("mesosoma", this.mesosoma);
        partsByName.put("head", this.head);
        partsByName.put("right_antenna_base", this.rightAntennaBase);
        partsByName.put("right_antenna_tip", this.rightAntennaTip);
        partsByName.put("left_antenna_base", this.leftAntennaBase);
        partsByName.put("left_antenna_tip", this.leftAntennaTip);
        partsByName.put("right_mandible", this.rightMandible);
        partsByName.put("left_mandible", this.leftMandible);
        partsByName.put("head_accessories", this.headAccessories);
        partsByName.put("attach_head_top", this.attachHeadTop);
        partsByName.put("attach_face", this.attachFace);
        partsByName.put("petiole", this.petiole);
        partsByName.put("gaster", this.gaster);
        partsByName.put("gaster_accessories", this.gasterAccessories);
        partsByName.put("attach_gaster_top", this.attachGasterTop);
        partsByName.put("right_manipulator_upper", this.rightManipulatorUpper);
        partsByName.put("right_manipulator_lower", this.rightManipulatorLower);
        partsByName.put("right_hand_item", this.rightHandItem);
        partsByName.put("right_middle_leg_upper", this.rightMiddleLegUpper);
        partsByName.put("right_middle_leg_lower", this.rightMiddleLegLower);
        partsByName.put("right_hind_leg_upper", this.rightHindLegUpper);
        partsByName.put("right_hind_leg_lower", this.rightHindLegLower);
        partsByName.put("left_manipulator_upper", this.leftManipulatorUpper);
        partsByName.put("left_manipulator_lower", this.leftManipulatorLower);
        partsByName.put("left_hand_item", this.leftHandItem);
        partsByName.put("left_middle_leg_upper", this.leftMiddleLegUpper);
        partsByName.put("left_middle_leg_lower", this.leftMiddleLegLower);
        partsByName.put("left_hind_leg_upper", this.leftHindLegUpper);
        partsByName.put("left_hind_leg_lower", this.leftHindLegLower);
        partsByName.put("clothing", this.clothing);
        partsByName.put("attach_waist", this.attachWaist);
        partsByName.put("accessories", this.accessories);
        partsByName.put("attach_back", this.attachBack);
        partsByName.put("attach_chest", this.attachChest);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition mesh = meshDefinition.getRoot();

        PartDefinition rootBone = mesh.addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = rootBone.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, -10.5F, 1.0F));
        PartDefinition mesosoma = body.addOrReplaceChild("mesosoma", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-2.5F, -8.8815F, -2.5F, 5.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3028F, 0.0F, 0.0F));
        PartDefinition head = mesosoma.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -6.5F, -5.5F, 8.0F, 7.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -8.3815F, -0.0006F, -0.3028F, 0.0F, 0.0F));
        PartDefinition rightAntennaBase = head.addOrReplaceChild("right_antenna_base", CubeListBuilder.create().texOffs(56, 15)
                .addBox(-0.5F, -5.6235F, -0.5F, 1.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(-1.5F, -6.0F, -3.5F, 0.4011F, 0.0F, -0.5587F));
        PartDefinition rightAntennaTip = rightAntennaBase.addOrReplaceChild("right_antenna_tip", CubeListBuilder.create().texOffs(32, 32)
                .addBox(-0.5F, -0.5F, -4.899F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0004F, -5.1235F, 0.0003F, -0.2007F, 0.6116F, 0.0F));
        PartDefinition leftAntennaBase = head.addOrReplaceChild("left_antenna_base", CubeListBuilder.create().texOffs(56, 15).mirror()
                .addBox(-0.5F, -5.6235F, -0.5F, 1.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(1.5F, -6.0F, -3.5F, 0.4011F, 0.0F, 0.5587F));
        PartDefinition leftAntennaTip = leftAntennaBase.addOrReplaceChild("left_antenna_tip", CubeListBuilder.create().texOffs(32, 32).mirror()
                .addBox(-0.5F, -0.5F, -4.899F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(-0.0004F, -5.1235F, 0.0003F, -0.2007F, -0.6116F, 0.0F));
        PartDefinition rightMandible = head.addOrReplaceChild("right_mandible", CubeListBuilder.create().texOffs(48, 15)
                .addBox(-1.0F, -0.5F, -2.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.0F, 0.0F, -4.5F, 0.0F, 0.3491F, 0.0F));
        PartDefinition leftMandible = head.addOrReplaceChild("left_mandible", CubeListBuilder.create().texOffs(48, 15).mirror()
                .addBox(-1.0F, -0.5F, -2.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.0F, 0.0F, -4.5F, 0.0F, -0.3491F, 0.0F));
        PartDefinition headAccessories = head.addOrReplaceChild("head_accessories", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition attachHeadTop = headAccessories.addOrReplaceChild("attach_head_top", CubeListBuilder.create(),
                PartPose.offset(0.0F, -6.5F, -2.0F));
        PartDefinition attachFace = headAccessories.addOrReplaceChild("attach_face", CubeListBuilder.create(),
                PartPose.offset(0.0F, -3.0F, -5.5F));
        PartDefinition petiole = mesosoma.addOrReplaceChild("petiole", CubeListBuilder.create().texOffs(52, 0)
                .addBox(-1.0F, -1.5F, -1.4384F, 2.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.1192F, 2.0581F, -0.5479F, 0.0F, 0.0F));
        PartDefinition gaster = petiole.addOrReplaceChild("gaster", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-3.5F, -3.5F, -0.2679F, 7.0F, 7.0F, 9.0F).texOffs(0, 30)
                .addBox(-2.5F, -2.5F, -1.2679F, 5.0F, 5.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, -0.1214F, 2.5466F, -0.1674F, 0.0F, 0.0F));
        PartDefinition gasterAccessories = gaster.addOrReplaceChild("gaster_accessories", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition attachGasterTop = gasterAccessories.addOrReplaceChild("attach_gaster_top", CubeListBuilder.create(),
                PartPose.offset(0.0F, -3.5F, 4.2321F));
        PartDefinition rightManipulatorUpper = mesosoma.addOrReplaceChild("right_manipulator_upper", CubeListBuilder.create().texOffs(52, 7)
                .addBox(-1.0F, -1.0F, -3.458F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(-3.0F, -6.2935F, -1.7006F, 0.234F, 0.1747F, 0.0F));
        PartDefinition rightManipulatorLower = rightManipulatorUpper.addOrReplaceChild("right_manipulator_lower", CubeListBuilder.create().texOffs(48, 23)
                .addBox(-1.0F, -1.0F, -3.5414F, 2.0F, 2.0F, 4.0F).texOffs(48, 18)
                .addBox(-1.5F, -1.0F, -4.5414F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0001F, 0.0002F, -2.958F, -0.5173F, -0.384F, 0.0F));
        PartDefinition rightHandItem = rightManipulatorLower.addOrReplaceChild("right_hand_item", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, -4.0414F));
        PartDefinition rightMiddleLegUpper = mesosoma.addOrReplaceChild("right_middle_leg_upper", CubeListBuilder.create().texOffs(0, 46)
                .addBox(-6.2663F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.5F, -1.5509F, -1.6108F, 0.0F, -0.404F, 0.5571F));
        PartDefinition rightMiddleLegLower = rightMiddleLegUpper.addOrReplaceChild("right_middle_leg_lower", CubeListBuilder.create().texOffs(32, 15)
                .addBox(-1.0F, -0.5282F, -1.0F, 2.0F, 14.0F, 2.0F),
                PartPose.offsetAndRotation(-5.7663F, -0.0004F, -0.0001F, -0.6306F, 0.0F, -0.2316F));
        PartDefinition rightHindLegUpper = mesosoma.addOrReplaceChild("right_hind_leg_upper", CubeListBuilder.create().texOffs(0, 50)
                .addBox(-6.2663F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.5F, -0.0299F, 1.5809F, 0.0F, 0.6435F, 0.2217F));
        PartDefinition rightHindLegLower = rightHindLegUpper.addOrReplaceChild("right_hind_leg_lower", CubeListBuilder.create().texOffs(40, 15)
                .addBox(-1.0F, -0.8372F, -1.0F, 2.0F, 14.0F, 2.0F),
                PartPose.offsetAndRotation(-5.7663F, -0.0003F, 0.0002F, 0.0389F, 0.0F, -0.1049F));
        PartDefinition leftManipulatorUpper = mesosoma.addOrReplaceChild("left_manipulator_upper", CubeListBuilder.create().texOffs(52, 7).mirror()
                .addBox(-1.0F, -1.0F, -3.458F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(3.0F, -6.2935F, -1.7006F, 0.234F, -0.1747F, 0.0F));
        PartDefinition leftManipulatorLower = leftManipulatorUpper.addOrReplaceChild("left_manipulator_lower", CubeListBuilder.create().texOffs(48, 23).mirror()
                .addBox(-1.0F, -1.0F, -3.5414F, 2.0F, 2.0F, 4.0F).texOffs(48, 18)
                .addBox(-1.5F, -1.0F, -4.5414F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-0.0001F, 0.0002F, -2.958F, -0.5173F, 0.384F, 0.0F));
        PartDefinition leftHandItem = leftManipulatorLower.addOrReplaceChild("left_hand_item", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, -4.0414F));
        PartDefinition leftMiddleLegUpper = mesosoma.addOrReplaceChild("left_middle_leg_upper", CubeListBuilder.create().texOffs(0, 46).mirror()
                .addBox(-0.7337F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.5F, -1.5509F, -1.6108F, 0.0F, 0.404F, -0.5571F));
        PartDefinition leftMiddleLegLower = leftMiddleLegUpper.addOrReplaceChild("left_middle_leg_lower", CubeListBuilder.create().texOffs(32, 15).mirror()
                .addBox(-1.0F, -0.5282F, -1.0F, 2.0F, 14.0F, 2.0F),
                PartPose.offsetAndRotation(5.7663F, -0.0004F, -0.0001F, -0.6306F, 0.0F, 0.2316F));
        PartDefinition leftHindLegUpper = mesosoma.addOrReplaceChild("left_hind_leg_upper", CubeListBuilder.create().texOffs(0, 50).mirror()
                .addBox(-0.7337F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.5F, -0.0299F, 1.5809F, 0.0F, -0.6435F, -0.2217F));
        PartDefinition leftHindLegLower = leftHindLegUpper.addOrReplaceChild("left_hind_leg_lower", CubeListBuilder.create().texOffs(40, 15).mirror()
                .addBox(-1.0F, -0.8372F, -1.0F, 2.0F, 14.0F, 2.0F),
                PartPose.offsetAndRotation(5.7663F, -0.0003F, 0.0002F, 0.0389F, 0.0F, 0.1049F));
        PartDefinition clothing = mesosoma.addOrReplaceChild("clothing", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition attachWaist = clothing.addOrReplaceChild("attach_waist", CubeListBuilder.create(),
                PartPose.offset(0.0F, -0.8815F, 0.0F));
        PartDefinition accessories = mesosoma.addOrReplaceChild("accessories", CubeListBuilder.create(),
                PartPose.offset(0.0F, -8.3815F, -0.0006F));
        PartDefinition attachBack = accessories.addOrReplaceChild("attach_back", CubeListBuilder.create(),
                PartPose.offset(0.0F, 3.5F, 2.5006F));
        PartDefinition attachChest = accessories.addOrReplaceChild("attach_chest", CubeListBuilder.create(),
                PartPose.offset(0.0F, 3.5F, -2.4994F));

        return LayerDefinition.create(meshDefinition, 64, 64);
    }

    @Override
    public void setupAnim(MyrmidRenderState state) {
        super.setupAnim(state); // resets every part to its rest pose
        MyrmidPoseComposer.apply(state, this.partsByName);
    }

    /**
     * Moves the pose stack onto a named attachment point (e.g. "right_hand_item",
     * "attach_back"), following the live, animated part transforms. Use from a
     * render layer to place held items or profession gear.
     */
    public void translateToAttachment(String name, PoseStack poseStack) {
        String[] chain = ATTACHMENT_PATHS.get(name);
        if (chain == null) throw new IllegalArgumentException("Unknown Myrmid attachment: " + name);
        this.root().translateAndRotate(poseStack);
        ModelPart part = this.root();
        for (String child : chain) {
            part = part.getChild(child);
            part.translateAndRotate(poseStack);
        }
    }
}
