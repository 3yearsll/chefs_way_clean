declare namespace API {
  type BaseResponseBoolean = {
    code?: number
    data?: boolean
    message?: string
  }

  type ChangePasswordRequest = {
    /** 原密码 */
    oldPassword?: string
    /** 新密码 */
    newPassword?: string
    /** 确认新密码 */
    confirmPassword?: string
  }

  type BaseResponseCookAssistantVO = {
    code?: number
    data?: CookAssistantVO
    message?: string
  }

  type BaseResponseIngredientVO = {
    code?: number
    data?: IngredientVO
    message?: string
  }

  type BaseResponseInteger = {
    code?: number
    data?: number
    message?: string
  }

  type BaseResponseListIngredientVO = {
    code?: number
    data?: IngredientVO[]
    message?: string
  }

  type BaseResponseListMessage = {
    code?: number
    data?: Message[]
    message?: string
  }

  type BaseResponseListTokenUsageStatVO = {
    code?: number
    data?: TokenUsageStatVO[]
    message?: string
  }

  type BaseResponseListRecipeIngredientDetailVO = {
    code?: number
    data?: RecipeIngredientDetailVO[]
    message?: string
  }

  type BaseResponseListRecipeIngredientVO = {
    code?: number
    data?: RecipeIngredientVO[]
    message?: string
  }

  type BaseResponseListRecipeStepVO = {
    code?: number
    data?: RecipeStepVO[]
    message?: string
  }

  type BaseResponseListRecipeVO = {
    code?: number
    data?: RecipeVO[]
    message?: string
  }

  type BaseResponseListString = {
    code?: number
    data?: string[]
    message?: string
  }

  type BaseResponseLoginUserVO = {
    code?: number
    data?: LoginUserVO
    message?: string
  }

  type BaseResponseLong = {
    code?: number
    data?: number
    message?: string
  }

  type BaseResponseMapStringListRecipeIngredientDetailVO = {
    code?: number
    data?: Record<string, any>
    message?: string
  }

  type BaseResponseMapStringListShoppingListVO = {
    code?: number
    data?: Record<string, any>
    message?: string
  }

  type BaseResponseMenuItem = {
    code?: number
    data?: MenuItem
    message?: string
  }

  type BaseResponseMenuSuggestResponse = {
    code?: number
    data?: MenuSuggestResponse
    message?: string
  }

  type BaseResponsePageIngredientVO = {
    code?: number
    data?: PageIngredientVO
    message?: string
  }

  type BaseResponsePagePost = {
    code?: number
    data?: PagePost
    message?: string
  }

  type BaseResponsePagePostVO = {
    code?: number
    data?: PagePostVO
    message?: string
  }

  type BaseResponsePageRecipeVO = {
    code?: number
    data?: PageRecipeVO
    message?: string
  }

  type BaseResponsePageShoppingListVO = {
    code?: number
    data?: PageShoppingListVO
    message?: string
  }

  type BaseResponsePageUser = {
    code?: number
    data?: PageUser
    message?: string
  }

  type BaseResponsePageUserVO = {
    code?: number
    data?: PageUserVO
    message?: string
  }

  type BaseResponsePostVO = {
    code?: number
    data?: PostVO
    message?: string
  }

  type BaseResponseRecipeDetailVO = {
    code?: number
    data?: RecipeDetailVO
    message?: string
  }

  type BaseResponseRecipeStepOptimizeResponse = {
    code?: number
    data?: RecipeStepOptimizeResponse
    message?: string
  }

  type BaseResponseRecipeVO = {
    code?: number
    data?: RecipeVO
    message?: string
  }

  type BaseResponseShoppingListStatisticsVO = {
    code?: number
    data?: ShoppingListStatisticsVO
    message?: string
  }

  type BaseResponseShoppingListVO = {
    code?: number
    data?: ShoppingListVO
    message?: string
  }

  type BaseResponseString = {
    code?: number
    data?: string
    message?: string
  }

  type BaseResponseUser = {
    code?: number
    data?: User
    message?: string
  }

  type BaseResponseUserTokenAccountVO = {
    code?: number
    data?: UserTokenAccountVO
    message?: string
  }

  type BaseResponseUserVO = {
    code?: number
    data?: UserVO
    message?: string
  }

  type batchAddUsingStoredProcedureParams = {
    recipeId: number
  }

  type calculateIngredientsForServingsParams = {
    recipeId: number
    targetServings: number
  }

  type canDeleteIngredientParams = {
    id: number
  }

  type clearConversationParams = {
    conversationId: string
  }

  type clearImageCacheParams = {
    coverKey: string
  }

  type convertUnitParams = {
    quantity: string
    fromUnit: string
    toUnit: string
  }

  type CookAssistantRequest = {
    /** 会话ID，不传则创建新会话 */
    conversationId?: string
    /** 用户消息内容 */
    message: string
    /** 上下文信息，如当前菜谱名称 */
    context?: string
  }

  type CookAssistantVO = {
    /** 会话ID */
    conversationId?: string
    /** AI回复内容 */
    reply?: string
    /** 输入Token数量 */
    promptTokens?: number
    /** 输出Token数量 */
    completionTokens?: number
    /** 总Token数量 */
    totalTokens?: number
    /** 用户剩余可用Token */
    remainingTokens?: number
    /** 本次对话耗时（毫秒） */
    elapsedMs?: number
    /** 剩余可用消息数 */
    remainingMessages?: number
  }

  type copyIngredientsToRecipeParams = {
    sourceRecipeId: number
    targetRecipeId: number
  }

  type countRecipesByIngredientParams = {
    ingredientId: number
  }

  type DeleteRequest = {
    id?: number
  }

  type evictGalleryCacheParams = {
    recipeId?: number
  }

  type getConversationMessagesParams = {
    conversationId: string
  }

  type getImageProxyParams = {
    coverKey: string
  }

  type getIngredientByIdParams = {
    id: number
  }

  type getIngredientsByCategoryParams = {
    category: string
  }

  type getLatestRecipesParams = {
    limit?: number
  }

  type getPopularRecipesParams = {
    limit?: number
  }

  type getPostVOByIdParams = {
    id: number
  }

  type getRecipeIngredientDetailsParams = {
    recipeId: number
  }

  type getRecipeIngredientsByCategoryParams = {
    recipeId: number
  }

  type getRecipeIngredientsParams = {
    recipeId: number
  }

  type getRecipeParams = {
    id: number
  }

  type getRecipesByCategoryParams = {
    category: string
    limit?: number
  }

  type getRecipeStepsParams = {
    recipeId: number
  }

  type getRecipeWithIngredientsParams = {
    id: number
  }

  type getShoppingListItemByIdParams = {
    id: number
  }

  type getUserByIdParams = {
    id: number
  }

  type getUserVOByIdParams = {
    id: number
  }

  type IngredientAddRequest = {
    name?: string
    category?: string
    defaultUnit?: string
  }

  type IngredientQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    name?: string
    category?: string
    searchText?: string
  }

  type IngredientSummary = {
    totalCount?: number
    mainCount?: number
    auxiliaryCount?: number
    seasoningCount?: number
  }

  type IngredientUpdateRequest = {
    id?: number
    name?: string
    category?: string
    defaultUnit?: string
  }

  type IngredientVO = {
    id?: number
    name?: string
    category?: string
    defaultUnit?: string
    createTime?: string
    updateTime?: string
  }

  type listShoppingListByUserIdParams = {
    userId: number
    current?: number
    pageSize?: number
  }

  type LoginUserVO = {
    id?: number
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    token?: string
    createTime?: string
    updateTime?: string
  }

  type MenuItem = {
    name?: string
    desc?: string
    estimatedMinutes?: number
    tags?: string[]
    difficulty?: string
    matchedLocalRecipeId?: string
    external?: boolean
    reason?: string
  }

  type MenuReplaceRequest = {
    scene?: string
    people?: number
    oldItemName?: string
    currentMenu?: string[]
    preferences?: Preferences
  }

  type MenuSuggestRequest = {
    scene?: string
    people?: number
    count?: number
    targetMinutes?: number
    preferences?: Preferences
    exclude?: string[]
    currentMenu?: string[]
    userRecipes?: UserRecipe[]
  }

  type MenuSuggestResponse = {
    items?: MenuItem[]
    responseTime?: number
    promptTokens?: number
    completionTokens?: number
    totalTokens?: number
    remainingTokens?: number
  }

  type Message = {
    messageType?: 'USER' | 'ASSISTANT' | 'SYSTEM' | 'TOOL'
    metadata?: Record<string, any>
    content?: string
  }

  type OptimizedStep = {
    stepId?: string
    recipeId?: string
    recipeName?: string
    title?: string
    note?: string
    estMinutes?: number
    optimizedOrder?: number
    startMinute?: number
    endMinute?: number
    parallelGroup?: number
    canParallel?: boolean
    dependencies?: string[]
  }

  type OrderItem = {
    column?: string
    asc?: boolean
  }

  type PageIngredientVO = {
    records?: IngredientVO[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PageIngredientVO
    searchCount?: PageIngredientVO
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PagePost = {
    records?: Post[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PagePost
    searchCount?: PagePost
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PagePostVO = {
    records?: PostVO[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PagePostVO
    searchCount?: PagePostVO
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PageRecipeVO = {
    records?: RecipeVO[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PageRecipeVO
    searchCount?: PageRecipeVO
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PageShoppingListVO = {
    records?: ShoppingListVO[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PageShoppingListVO
    searchCount?: PageShoppingListVO
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PageUser = {
    records?: User[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PageUser
    searchCount?: PageUser
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type PageUserVO = {
    records?: UserVO[]
    total?: number
    size?: number
    current?: number
    orders?: OrderItem[]
    optimizeCountSql?: PageUserVO
    searchCount?: PageUserVO
    optimizeJoinOfCountSql?: boolean
    maxLimit?: number
    countId?: string
    pages?: number
  }

  type Post = {
    id?: number
    title?: string
    content?: string
    tags?: string
    thumbNum?: number
    favourNum?: number
    userId?: number
    createTime?: string
    updateTime?: string
    isDelete?: number
  }

  type PostAddRequest = {
    title?: string
    content?: string
    tags?: string[]
  }

  type PostEditRequest = {
    id?: number
    title?: string
    content?: string
    tags?: string[]
  }

  type PostFavourAddRequest = {
    postId?: number
  }

  type PostFavourQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    postQueryRequest?: PostQueryRequest
    userId?: number
  }

  type PostQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    notId?: number
    searchText?: string
    title?: string
    content?: string
    tags?: string[]
    orTags?: string[]
    userId?: number
    favourUserId?: number
  }

  type PostThumbAddRequest = {
    postId?: number
  }

  type PostUpdateRequest = {
    id?: number
    title?: string
    content?: string
    tags?: string[]
  }

  type PostVO = {
    id?: number
    title?: string
    content?: string
    thumbNum?: number
    favourNum?: number
    userId?: number
    createTime?: string
    updateTime?: string
    tagList?: string[]
    user?: UserVO
    hasThumb?: boolean
    hasFavour?: boolean
  }

  type Preferences = {
    avoid?: string[]
    taste?: string[]
    methods?: string[]
  }

  type RecipeAddRequest = {
    name?: string
    category?: string
    tags?: string[]
    introduction?: string
    coverKey?: string
  }

  type RecipeCoverRequest = {
    recipeId?: number
    isCreating?: boolean
  }

  type RecipeDetailVO = {
    id?: number
    name?: string
    category?: string
    tags?: string[]
    introduction?: string
    coverKey?: string
    stepCount?: number
    createTime?: string
    updateTime?: string
    steps?: RecipeStepVO[]
    ingredients?: RecipeIngredientVO[]
    servings?: number
    totalTime?: number
  }

  type RecipeIngredientAddRequest = {
    recipeId?: number
    ingredientId?: number
    quantity?: number
    unit?: string
    category?: string
  }

  type RecipeIngredientBatchRequest = {
    recipeId?: number
    ingredients?: RecipeIngredientAddRequest[]
  }

  type RecipeIngredientDetailVO = {
    id?: number
    recipeId?: number
    ingredientId?: number
    ingredientName?: string
    ingredientCategory?: string
    ingredientDefaultUnit?: string
    quantity?: number
    unit?: string
    category?: string
    sortOrder?: number
    note?: string
    isOptional?: boolean
    createTime?: string
    updateTime?: string
  }

  type RecipeIngredientUpdateRequest = {
    id?: number
    quantity?: number
    unit?: string
    category?: string
    note?: string
    isOptional?: boolean
    sortOrder?: number
  }

  type RecipeIngredientVO = {
    ingredientId?: number
    ingredientName?: string
    ingredientCategory?: string
    quantity?: number
    unit?: string
    category?: string
    sortOrder?: number
  }

  type RecipeQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    name?: string
    category?: string
    tags?: string[]
    introduction?: string
    searchText?: string
    userId?: number
  }

  type RecipeStep = {
    id?: number
    recipeId?: number
    title?: string
    note?: string
    orderIndex?: number
    estMinutes?: number
    positionX?: number
    positionY?: number
    parallelizable?: number
    createTime?: string
    updateTime?: string
    isDelete?: number
  }

  type RecipeStepBulkSaveRequest = {
    recipeId?: number
    items?: RecipeStepUpsertItem[]
  }

  type RecipeStepGroup = {
    recipeId?: string
    recipeName?: string
    steps?: RecipeStep[]
  }

  type RecipeStepOptimizeRequest = {
    recipeGroups?: RecipeStepGroup[]
    parallelLimit?: number
    optimizeTarget?: string
  }

  type RecipeStepOptimizeResponse = {
    optimizedSteps?: OptimizedStep[]
    originalTotalMinutes?: number
    optimizedTotalMinutes?: number
    savedMinutes?: number
    suggestion?: string
    responseTime?: number
    promptTokens?: number
    completionTokens?: number
    totalTokens?: number
    remainingTokens?: number
  }

  type RecipeStepUpsertItem = {
    id?: number
    title?: string
    note?: string
    estMinutes?: number
    positionX?: number
    positionY?: number
    parallelizable?: boolean
  }

  type RecipeStepVO = {
    id?: number
    recipeId?: number
    title?: string
    note?: string
    orderIndex?: number
    estMinutes?: number
    positionX?: number
    positionY?: number
    parallelizable?: number
    createTime?: string
    updateTime?: string
  }

  type RecipeUpdateRequest = {
    id?: number
    name?: string
    category?: string
    tags?: string[]
    introduction?: string
  }

  type RecipeVO = {
    id?: number
    name?: string
    category?: string
    tags?: string[]
    introduction?: string
    coverKey?: string
    stepCount?: number
    createTime?: string
    updateTime?: string
    servings?: number
    totalTime?: number
    ingredients?: RecipeIngredientDetailVO[]
    ingredientsByCategory?: Record<string, any>
    ingredientSummary?: IngredientSummary
  }

  type removeAllIngredientsFromRecipeParams = {
    recipeId: number
  }

  type saveRecipeStepsParams = {
    recipeId: number
  }

  type searchIngredientsByNameParams = {
    name: string
  }

  type ShoppingListAddRequest = {
    ingredientId?: number
    quantity?: number
    unit?: string
    note?: string
  }

  type ShoppingListBatchAddRequest = {
    recipeId?: number
    servingsMultiplier?: number
  }

  type ShoppingListBatchDeleteRequest = {
    ids?: number[]
  }

  type ShoppingListBatchStatusRequest = {
    ids?: number[]
    isPurchased?: number
  }

  type ShoppingListQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    userId?: number
    ingredientId?: number
    isPurchased?: number
    ingredientName?: string
    ingredientCategory?: string
  }

  type ShoppingListStatisticsVO = {
    totalItems?: number
    unpurchasedItems?: number
    purchasedItems?: number
    completionRate?: number
    mainIngredientCount?: number
    auxiliaryIngredientCount?: number
    seasoningIngredientCount?: number
  }

  type ShoppingListUpdateRequest = {
    id?: number
    quantity?: number
    unit?: string
    isPurchased?: number
    note?: string
  }

  type ShoppingListVO = {
    id?: number
    userId?: number
    ingredientId?: number
    ingredientName?: string
    ingredientCategory?: string
    quantity?: number
    unit?: string
    isPurchased?: number
    note?: string
    ingredientDescription?: string
    createTime?: string
    updateTime?: string
  }

  type togglePurchaseStatusParams = {
    id: number
  }

  type uploadFileParams = {
    uploadFileRequest: UploadFileRequest
  }

  type UploadFileRequest = {
    biz?: string
  }

  type uploadRecipeCoverParams = {
    recipeCoverRequest: RecipeCoverRequest
  }

  type User = {
    id?: number
    userAccount?: string
    userPassword?: string
    unionId?: string
    mpOpenId?: string
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    createTime?: string
    updateTime?: string
    isDelete?: number
  }

  type UserAddRequest = {
    userName?: string
    userAccount?: string
    userAvatar?: string
    userRole?: string
  }

  type UserLoginRequest = {
    userAccount?: string
    userPassword?: string
  }

  type UserQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    unionId?: string
    mpOpenId?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type UserRecipe = {
    id?: string
    name?: string
    tags?: string[]
    estimatedMinutes?: number
  }

  type UserRegisterRequest = {
    userAccount?: string
    userPassword?: string
    checkPassword?: string
  }

  type TokenUsageStatVO = {
    /** 统计日期 */
    statDate?: string
    /** 当日消耗的Token总数 */
    totalTokens?: number
  }

  type UserTokenAccountVO = {
    /** 用户ID */
    userId?: number
    /** 总获得Token数 */
    totalTokens?: number
    /** 已使用Token数 */
    usedTokens?: number
    /** 可用Token数 */
    availableTokens?: number
    /** 套餐类型：free/basic/premium */
    packageType?: string
    /** 每日Token限额 */
    dailyLimit?: number
    /** 今日已使用Token数 */
    todayUsed?: number
    /** 本月已使用Token数 */
    monthUsed?: number
    /** 总对话次数 */
    totalConversations?: number
    /** 最后使用时间 */
    lastUsedAt?: string
    /** Token过期时间 */
    expireAt?: string
  }

  type UserUpdateMyRequest = {
    userName?: string
    userAvatar?: string
    userProfile?: string
  }

  type UserUpdateRequest = {
    id?: number
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
  }

  type UserVO = {
    id?: number
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    createTime?: string
  }
}
