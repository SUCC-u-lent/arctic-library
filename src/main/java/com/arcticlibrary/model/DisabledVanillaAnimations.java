//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.model;

public enum DisabledVanillaAnimations {
        NONE,
        ARMS,
        LEGS,
        ARMS_AND_LEGS,
        ARMS_AND_LEGS_EXCEPT_HOLDING,
        HEAD,
        ARMS_AND_HEAD,
        LEGS_AND_HEAD,
        ALL,
        BODY,
        LEGS_AND_BODY,
        ARMS_AND_BODY,
        HEAD_AND_BODY,
        ALL_EXCEPT_HEAD,
        ALL_EXCEPT_ARMS,
        ALL_EXCEPT_LEGS,
        ALL_EXCEPT_BODY;



        public boolean pausesHead() {
            return switch (this) {
                case ALL, ALL_EXCEPT_ARMS, ALL_EXCEPT_LEGS, ALL_EXCEPT_BODY, HEAD, ARMS_AND_HEAD, LEGS_AND_HEAD,
                     HEAD_AND_BODY -> true;
                default -> false;
            };
        }

        public boolean pausesBody() {
            return switch (this) {
                case ALL,BODY,  ARMS_AND_BODY, LEGS_AND_BODY, HEAD_AND_BODY, ALL_EXCEPT_HEAD,ALL_EXCEPT_ARMS,ALL_EXCEPT_LEGS -> true;
                default -> false;
            };
        }

        public boolean pausesArms() {
            return switch (this) {
                case ALL,ARMS, ARMS_AND_LEGS, ARMS_AND_LEGS_EXCEPT_HOLDING, ARMS_AND_HEAD, ARMS_AND_BODY, ALL_EXCEPT_HEAD,ALL_EXCEPT_LEGS,ALL_EXCEPT_BODY -> true;
                default -> false;
            };
        }

        public boolean pausesHoldItem() {
            return switch (this) {
                case ALL,ARMS, ARMS_AND_LEGS, ARMS_AND_HEAD, ARMS_AND_BODY, ALL_EXCEPT_HEAD,ALL_EXCEPT_LEGS,ALL_EXCEPT_BODY -> true;
                default -> false;
            };
        }

        public boolean pausesLegs() {
            return switch (this) {
                case ALL, LEGS, ARMS_AND_LEGS, ARMS_AND_LEGS_EXCEPT_HOLDING, LEGS_AND_HEAD, LEGS_AND_BODY, ALL_EXCEPT_HEAD,ALL_EXCEPT_ARMS,ALL_EXCEPT_BODY -> true;
                default -> false;
            };
        }
    }